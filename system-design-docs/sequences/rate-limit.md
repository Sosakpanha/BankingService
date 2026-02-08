# Rate Limiting Flow - Sequence Diagram

## Overview
This diagram shows how the API Gateway implements rate limiting to protect backend services from abuse and ensure fair resource allocation.

## Flow Description

1. User sends a request through the frontend
2. API Gateway checks the rate limiter before forwarding
3. If under limit, request proceeds to the service
4. If limit exceeded, request is rejected with 429 status

---

## Sequence Diagram

```mermaid
sequenceDiagram
    participant U as User
    participant GW as API Gateway
    participant RL as Rate Limiter
    participant PAY as Payment Service
    participant REDIS as Redis

    Note over U,REDIS: Scenario 1: Under Limit
    U->>GW: POST /payments
    GW->>RL: Check rate limit (user:123)
    RL->>REDIS: INCR user:123:requests
    REDIS-->>RL: Current count: 45
    RL->>REDIS: GET user:123:requests
    REDIS-->>RL: 45/100 (within limit)
    RL-->>GW: ALLOW

    GW->>PAY: Forward request
    PAY-->>GW: 200 OK + response
    GW-->>U: 200 OK

    Note over U,REDIS: Scenario 2: Limit Exceeded
    U->>GW: POST /payments
    GW->>RL: Check rate limit (user:123)
    RL->>REDIS: INCR user:123:requests
    REDIS-->>RL: Current count: 101
    RL->>REDIS: GET user:123:requests
    REDIS-->>RL: 101/100 (EXCEEDED)
    RL-->>GW: DENY

    GW-->>U: 429 Too Many Requests

    Note over REDIS: TTL expires after 60 seconds
    REDIS->>REDIS: Reset counter
```

---

## Rate Limiting Strategies

### 1. Token Bucket Algorithm

**Best for:** Bursty traffic patterns

```javascript
class TokenBucketRateLimiter {
  constructor(capacity, refillRate) {
    this.capacity = capacity; // Max tokens
    this.tokens = capacity;
    this.refillRate = refillRate; // Tokens per second
    this.lastRefill = Date.now();
  }

  async tryConsume(userId, tokensNeeded = 1) {
    // Refill tokens based on time elapsed
    const now = Date.now();
    const elapsed = (now - this.lastRefill) / 1000;
    const tokensToAdd = elapsed * this.refillRate;

    this.tokens = Math.min(this.capacity, this.tokens + tokensToAdd);
    this.lastRefill = now;

    // Check if enough tokens
    if (this.tokens >= tokensNeeded) {
      this.tokens -= tokensNeeded;
      return { allowed: true, remaining: this.tokens };
    }

    return {
      allowed: false,
      remaining: 0,
      retryAfter: Math.ceil((tokensNeeded - this.tokens) / this.refillRate)
    };
  }
}
```

### 2. Sliding Window Log

**Best for:** Accurate rate limiting

```javascript
class SlidingWindowRateLimiter {
  async isAllowed(userId, limit, windowSeconds) {
    const now = Date.now();
    const windowStart = now - (windowSeconds * 1000);

    // Get all requests in current window
    const requests = await redis.zrangebyscore(
      `ratelimit:${userId}`,
      windowStart,
      now
    );

    if (requests.length < limit) {
      // Add current request
      await redis.zadd(`ratelimit:${userId}`, now, `${now}-${Math.random()}`);
      await redis.expire(`ratelimit:${userId}`, windowSeconds * 2);

      return {
        allowed: true,
        remaining: limit - requests.length - 1
      };
    }

    // Calculate retry time
    const oldestRequest = requests[0];
    const retryAfter = Math.ceil((oldestRequest + windowSeconds * 1000 - now) / 1000);

    return {
      allowed: false,
      remaining: 0,
      retryAfter
    };
  }
}
```

### 3. Fixed Window Counter

**Best for:** Simple, high-performance scenarios

```javascript
class FixedWindowRateLimiter {
  async isAllowed(userId, limit, windowSeconds) {
    const now = Date.now();
    const currentWindow = Math.floor(now / (windowSeconds * 1000));
    const key = `ratelimit:${userId}:${currentWindow}`;

    const count = await redis.incr(key);

    if (count === 1) {
      await redis.expire(key, windowSeconds);
    }

    if (count <= limit) {
      return {
        allowed: true,
        remaining: limit - count
      };
    }

    return {
      allowed: false,
      remaining: 0,
      retryAfter: windowSeconds
    };
  }
}
```

---

## Rate Limit Configuration

### Per-Endpoint Limits

| Endpoint | User Limit | IP Limit | Window |
|----------|------------|----------|--------|
| POST /login | 5 requests | 20 requests | 1 minute |
| POST /payments | 100 requests | 500 requests | 1 minute |
| GET /wallets/:id | 200 requests | 1000 requests | 1 minute |
| GET /transactions | 100 requests | 500 requests | 1 minute |
| POST /register | 3 requests | 10 requests | 1 hour |

### Configuration File
```json
{
  "rateLimits": {
    "endpoints": [
      {
        "path": "/api/v1/login",
        "method": "POST",
        "limits": [
          {
            "type": "user",
            "max": 5,
            "window": "1m"
          },
          {
            "type": "ip",
            "max": 20,
            "window": "1m"
          }
        ]
      },
      {
        "path": "/api/v1/payments",
        "method": "POST",
        "limits": [
          {
            "type": "user",
            "max": 100,
            "window": "1m"
          },
          {
            "type": "ip",
            "max": 500,
            "window": "1m"
          }
        ]
      }
    ],
    "global": {
      "user": {
        "max": 1000,
        "window": "1m"
      },
      "ip": {
        "max": 5000,
        "window": "1m"
      }
    }
  }
}
```

---

## API Gateway Implementation

### Express Middleware
```javascript
const Redis = require('ioredis');
const redis = new Redis();

function rateLimitMiddleware(options) {
  return async (req, res, next) => {
    const userId = req.user?.id || 'anonymous';
    const ip = req.ip;

    // Check user-based limit
    const userLimit = await checkRateLimit(`user:${userId}`, options.userLimit, options.window);

    // Check IP-based limit
    const ipLimit = await checkRateLimit(`ip:${ip}`, options.ipLimit, options.window);

    if (!userLimit.allowed || !ipLimit.allowed) {
      const retryAfter = Math.max(userLimit.retryAfter || 0, ipLimit.retryAfter || 0);

      res.set({
        'X-RateLimit-Limit': options.userLimit,
        'X-RateLimit-Remaining': 0,
        'X-RateLimit-Reset': Date.now() + (retryAfter * 1000),
        'Retry-After': retryAfter
      });

      return res.status(429).json({
        error: 'Too Many Requests',
        message: `Rate limit exceeded. Try again in ${retryAfter} seconds.`,
        retryAfter
      });
    }

    // Set rate limit headers
    res.set({
      'X-RateLimit-Limit': options.userLimit,
      'X-RateLimit-Remaining': userLimit.remaining,
      'X-RateLimit-Reset': Date.now() + (options.window * 1000)
    });

    next();
  };
}

// Usage
app.post('/api/v1/payments',
  rateLimitMiddleware({ userLimit: 100, ipLimit: 500, window: 60 }),
  paymentController.createPayment
);
```

### Redis Lua Script (Atomic Operation)
```lua
-- Rate limit check (sliding window)
local key = KEYS[1]
local limit = tonumber(ARGV[1])
local window = tonumber(ARGV[2])
local now = tonumber(ARGV[3])

-- Remove old entries
redis.call('ZREMRANGEBYSCORE', key, 0, now - window)

-- Count current requests
local count = redis.call('ZCARD', key)

if count < limit then
  -- Add new request
  redis.call('ZADD', key, now, now .. '-' .. math.random())
  redis.call('EXPIRE', key, window * 2)
  return {1, limit - count - 1}
else
  -- Get oldest request timestamp
  local oldest = redis.call('ZRANGE', key, 0, 0, 'WITHSCORES')[2]
  local retry_after = math.ceil((oldest + window - now) / 1000)
  return {0, 0, retry_after}
end
```

---

## Response Headers

### Standard Rate Limit Headers
```http
HTTP/1.1 429 Too Many Requests
X-RateLimit-Limit: 100
X-RateLimit-Remaining: 0
X-RateLimit-Reset: 1640000360
Retry-After: 60
Content-Type: application/json

{
  "error": "Too Many Requests",
  "message": "Rate limit exceeded. Try again in 60 seconds.",
  "retryAfter": 60
}
```

### Success Response Headers
```http
HTTP/1.1 200 OK
X-RateLimit-Limit: 100
X-RateLimit-Remaining: 45
X-RateLimit-Reset: 1640000360
Content-Type: application/json

{
  "paymentId": "payment-789",
  "status": "COMPLETED"
}
```

---

## Advanced Features

### 1. Dynamic Rate Limiting
```javascript
async function getDynamicLimit(userId) {
  const user = await getUserInfo(userId);

  // Premium users get higher limits
  if (user.tier === 'premium') {
    return 500;
  } else if (user.tier === 'business') {
    return 1000;
  }

  return 100; // Default
}
```

### 2. Rate Limit Bypass (Internal Services)
```javascript
function rateLimitMiddleware(options) {
  return async (req, res, next) => {
    // Bypass for internal service-to-service calls
    if (req.headers['x-internal-service-token'] === process.env.INTERNAL_TOKEN) {
      return next();
    }

    // Normal rate limiting
    // ...
  };
}
```

### 3. Distributed Rate Limiting
```javascript
// Using Redis for shared state across multiple API Gateway instances
class DistributedRateLimiter {
  constructor(redis) {
    this.redis = redis;
  }

  async checkLimit(key, limit, window) {
    const script = `
      -- Lua script for atomic rate limit check
      -- (See Lua script above)
    `;

    const result = await this.redis.eval(
      script,
      1,
      key,
      limit,
      window * 1000,
      Date.now()
    );

    return {
      allowed: result[0] === 1,
      remaining: result[1],
      retryAfter: result[2] || 0
    };
  }
}
```

---

## Monitoring & Metrics

### Key Metrics
1. **Rate limit hits** - Number of 429 responses
2. **Hit rate** - % of requests that hit the limit
3. **Top rate-limited users** - Users hitting limits most
4. **Top rate-limited endpoints** - Endpoints with most 429s

### Grafana Dashboard Query (Prometheus)
```promql
# Rate limit hit rate
rate(http_requests_total{status="429"}[5m])
/
rate(http_requests_total[5m])

# Top rate-limited users
topk(10, sum by (user_id) (rate(http_requests_total{status="429"}[5m])))

# Top rate-limited endpoints
topk(10, sum by (endpoint) (rate(http_requests_total{status="429"}[5m])))
```

---

## Testing

### Load Test Example (k6)
```javascript
import http from 'k6/http';
import { check, sleep } from 'k6';

export let options = {
  stages: [
    { duration: '1m', target: 200 }, // Ramp up
    { duration: '2m', target: 200 }, // Sustained load
  ],
  thresholds: {
    'http_req_failed{status:429}': ['rate>0.5'], // Expect 50%+ rate limited
  },
};

export default function () {
  const res = http.post('http://localhost:3000/api/v1/payments',
    JSON.stringify({ amount: 100 }),
    { headers: { 'Content-Type': 'application/json' } }
  );

  check(res, {
    'is rate limited': (r) => r.status === 429,
    'has retry-after header': (r) => r.headers['Retry-After'] !== undefined,
  });

  sleep(0.1);
}
```

---

## Best Practices

1. **Use Redis:** For distributed rate limiting across multiple instances
2. **Atomic Operations:** Use Lua scripts to avoid race conditions
3. **Clear Errors:** Provide helpful error messages with retry time
4. **Monitor Abuse:** Track and alert on unusual rate limit patterns
5. **Tier-based Limits:** Different limits for different user tiers
6. **Graceful Degradation:** Return cached data instead of hard errors
7. **Documentation:** Document rate limits in API docs
8. **Testing:** Load test to verify limits work under pressure
