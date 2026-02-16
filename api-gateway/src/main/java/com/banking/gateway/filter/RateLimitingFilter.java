package com.banking.gateway.filter;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.cloud.gateway.filter.GatewayFilterChain;
import org.springframework.cloud.gateway.filter.GlobalFilter;
import org.springframework.core.Ordered;
import org.springframework.data.redis.core.ReactiveRedisTemplate;
import org.springframework.http.HttpStatus;
import org.springframework.http.server.reactive.ServerHttpRequest;
import org.springframework.http.server.reactive.ServerHttpResponse;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ServerWebExchange;
import reactor.core.publisher.Mono;

import java.time.Duration;

/**
 * Rate Limiting Filter
 * Limits number of requests per user and per IP using Redis
 *
 * Uses Token Bucket algorithm:
 * - Each user/IP gets a bucket with N tokens
 * - Each request consumes 1 token
 * - Tokens are reset every minute
 * - If bucket is empty, reject with 429 Too Many Requests
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class RateLimitingFilter implements GlobalFilter, Ordered {

    private final ReactiveRedisTemplate<String, String> redisTemplate;

    @Value("${rate-limit.enabled:true}")
    private boolean rateLimitEnabled;

    @Value("${rate-limit.default-limit:100}")
    private int defaultLimit;

    @Value("${rate-limit.ip-limit:1000}")
    private int ipLimit;

    private static final Duration WINDOW_DURATION = Duration.ofMinutes(1);

    @Override
    public Mono<Void> filter(ServerWebExchange exchange, GatewayFilterChain chain) {
        if (!rateLimitEnabled) {
            return chain.filter(exchange);
        }

        ServerHttpRequest request = exchange.getRequest();
        String path = request.getPath().toString();

        // Extract user ID from headers (set by JWT filter)
        String userId = request.getHeaders().getFirst("X-User-Id");
        String ipAddress = getClientIp(request);

        log.debug("Rate limiting check for user: {}, IP: {}, path: {}", userId, ipAddress, path);

        // Check user rate limit (if authenticated)
        if (userId != null) {
            return checkRateLimit("user:" + userId, defaultLimit, exchange, chain);
        }

        // Check IP rate limit (for unauthenticated requests)
        return checkRateLimit("ip:" + ipAddress, ipLimit, exchange, chain);
    }

    /**
     * Check rate limit using Redis
     *
     * @param key Redis key (user:123 or ip:192.168.1.1)
     * @param limit Maximum requests allowed
     * @param exchange ServerWebExchange
     * @param chain GatewayFilterChain
     * @return Mono<Void>
     */
    private Mono<Void> checkRateLimit(String key, int limit, ServerWebExchange exchange, GatewayFilterChain chain) {
        String rateLimitKey = "rate_limit:" + key;

        return redisTemplate.opsForValue()
                .get(rateLimitKey)
                .defaultIfEmpty("0")
                .flatMap(currentCount -> {
                    int count = Integer.parseInt(currentCount);

                    if (count >= limit) {
                        log.warn("Rate limit exceeded for key: {} (current: {}, limit: {})", key, count, limit);
                        return onRateLimitExceeded(exchange, key, limit);
                    }

                    // Increment counter
                    return redisTemplate.opsForValue()
                            .increment(rateLimitKey)
                            .flatMap(newCount -> {
                                // Set expiration on first request
                                if (newCount == 1) {
                                    return redisTemplate.expire(rateLimitKey, WINDOW_DURATION)
                                            .then(addRateLimitHeaders(exchange, key, limit, newCount.intValue()))
                                            .then(chain.filter(exchange));
                                }

                                return addRateLimitHeaders(exchange, key, limit, newCount.intValue())
                                        .then(chain.filter(exchange));
                            });
                })
                .onErrorResume(e -> {
                    // On Redis error, allow request but log error
                    log.error("Redis error in rate limiting: {}", e.getMessage());
                    return chain.filter(exchange);
                });
    }

    /**
     * Add rate limit headers to response
     *
     * @param exchange ServerWebExchange
     * @param key Rate limit key
     * @param limit Maximum requests allowed
     * @param currentCount Current request count
     */
    private Mono<Void> addRateLimitHeaders(ServerWebExchange exchange, String key, int limit, int currentCount) {
        ServerHttpResponse response = exchange.getResponse();
        response.getHeaders().add("X-RateLimit-Limit", String.valueOf(limit));
        response.getHeaders().add("X-RateLimit-Remaining", String.valueOf(Math.max(0, limit - currentCount)));
        response.getHeaders().add("X-RateLimit-Reset", String.valueOf(WINDOW_DURATION.getSeconds()));
        return Mono.empty();
    }

    /**
     * Return 429 Too Many Requests
     */
    private Mono<Void> onRateLimitExceeded(ServerWebExchange exchange, String key, int limit) {
        ServerHttpResponse response = exchange.getResponse();
        response.setStatusCode(HttpStatus.TOO_MANY_REQUESTS);
        response.getHeaders().add("Content-Type", "application/json");
        response.getHeaders().add("X-RateLimit-Limit", String.valueOf(limit));
        response.getHeaders().add("X-RateLimit-Remaining", "0");
        response.getHeaders().add("X-RateLimit-Reset", String.valueOf(WINDOW_DURATION.getSeconds()));
        response.getHeaders().add("Retry-After", String.valueOf(WINDOW_DURATION.getSeconds()));

        String errorJson = String.format(
                "{\"error\":\"Too Many Requests\",\"message\":\"Rate limit exceeded. Max %d requests per minute.\",\"retryAfter\":%d}",
                limit, WINDOW_DURATION.getSeconds()
        );

        return response.writeWith(Mono.just(
                response.bufferFactory().wrap(errorJson.getBytes())
        ));
    }

    /**
     * Extract client IP address
     */
    private String getClientIp(ServerHttpRequest request) {
        String xff = request.getHeaders().getFirst("X-Forwarded-For");
        if (xff != null && !xff.isEmpty()) {
            return xff.split(",")[0].trim();
        }

        String remoteAddr = request.getRemoteAddress() != null ?
                request.getRemoteAddress().getAddress().getHostAddress() : "unknown";

        return remoteAddr;
    }

    @Override
    public int getOrder() {
        // Run after JWT authentication filter
        return -50;
    }
}
