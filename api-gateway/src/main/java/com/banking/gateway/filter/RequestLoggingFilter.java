package com.banking.gateway.filter;

import lombok.extern.slf4j.Slf4j;
import org.springframework.cloud.gateway.filter.GatewayFilterChain;
import org.springframework.cloud.gateway.filter.GlobalFilter;
import org.springframework.core.Ordered;
import org.springframework.http.server.reactive.ServerHttpRequest;
import org.springframework.http.server.reactive.ServerHttpResponse;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ServerWebExchange;
import reactor.core.publisher.Mono;

import java.time.Duration;
import java.time.Instant;

/**
 * Request Logging Filter
 * Logs all incoming requests and outgoing responses for monitoring and debugging
 *
 * Logs:
 * - Request: method, path, query params, IP address
 * - Response: status code, duration
 * - User information (if authenticated)
 */
@Slf4j
@Component
public class RequestLoggingFilter implements GlobalFilter, Ordered {

    @Override
    public Mono<Void> filter(ServerWebExchange exchange, GatewayFilterChain chain) {
        ServerHttpRequest request = exchange.getRequest();
        Instant startTime = Instant.now();

        // Extract request information
        String method = request.getMethod().name();
        String path = request.getPath().toString();
        String queryParams = request.getURI().getQuery();
        String ipAddress = getClientIp(request);
        String userId = request.getHeaders().getFirst("X-User-Id");
        String username = request.getHeaders().getFirst("X-Username");

        // Log request
        if (userId != null) {
            log.info("→ {} {} {} | User: {} ({}) | IP: {}",
                    method, path, queryParams != null ? "?" + queryParams : "",
                    username, userId, ipAddress);
        } else {
            log.info("→ {} {} {} | IP: {}",
                    method, path, queryParams != null ? "?" + queryParams : "", ipAddress);
        }

        // Continue with filter chain and log response
        return chain.filter(exchange)
                .then(Mono.fromRunnable(() -> {
                    ServerHttpResponse response = exchange.getResponse();
                    Instant endTime = Instant.now();
                    Duration duration = Duration.between(startTime, endTime);

                    int statusCode = response.getStatusCode() != null ?
                            response.getStatusCode().value() : 0;

                    // Log response
                    if (userId != null) {
                        log.info("← {} {} | Status: {} | Duration: {}ms | User: {} ({})",
                                method, path, statusCode, duration.toMillis(), username, userId);
                    } else {
                        log.info("← {} {} | Status: {} | Duration: {}ms",
                                method, path, statusCode, duration.toMillis());
                    }
                }));
    }

    /**
     * Extract client IP address
     */
    private String getClientIp(ServerHttpRequest request) {
        String xff = request.getHeaders().getFirst("X-Forwarded-For");
        if (xff != null && !xff.isEmpty()) {
            return xff.split(",")[0].trim();
        }

        return request.getRemoteAddress() != null ?
                request.getRemoteAddress().getAddress().getHostAddress() : "unknown";
    }

    @Override
    public int getOrder() {
        // Run last to measure total duration
        return Ordered.LOWEST_PRECEDENCE;
    }
}
