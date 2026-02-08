# Login Flow - Sequence Diagram

## Overview
This diagram shows the authentication flow when a user logs in to the banking system.

## Flow Description

1. User submits credentials via the frontend
2. API Gateway forwards the request to Auth Service
3. Auth Service validates credentials against the database
4. On success, Auth Service generates JWT access token and refresh token
5. Tokens are returned to the frontend for subsequent requests

---

## Sequence Diagram

```mermaid
sequenceDiagram
    participant U as User
    participant FE as Frontend
    participant GW as API Gateway
    participant AUTH as Auth Service
    participant DB as Auth DB

    U->>FE: Login (username, password)
    FE->>GW: POST /login
    GW->>AUTH: Forward request
    AUTH->>DB: Validate user credentials
    DB-->>AUTH: User record + hashed password

    alt Valid credentials
        AUTH->>AUTH: Verify password hash
        AUTH->>AUTH: Generate JWT tokens
        AUTH-->>GW: JWT Access + Refresh tokens
        GW-->>FE: 200 OK + tokens
        FE-->>U: Login successful
    else Invalid credentials
        AUTH-->>GW: 401 Unauthorized
        GW-->>FE: 401 Unauthorized
        FE-->>U: Login failed
    end
```

---

## API Contract

### Request
```http
POST /api/v1/login
Content-Type: application/json

{
  "username": "john.doe@example.com",
  "password": "SecurePassword123!"
}
```

### Response (Success)
```http
HTTP/1.1 200 OK
Content-Type: application/json

{
  "accessToken": "eyJhbGciOiJIUzI1NiIsInR5cCI6IkpXVCJ9...",
  "refreshToken": "eyJhbGciOiJIUzI1NiIsInR5cCI6IkpXVCJ9...",
  "expiresIn": 3600,
  "user": {
    "id": "uuid-123",
    "username": "john.doe@example.com",
    "role": "user"
  }
}
```

### Response (Failure)
```http
HTTP/1.1 401 Unauthorized
Content-Type: application/json

{
  "error": "Invalid credentials",
  "code": "AUTH_FAILED"
}
```

---

## JWT Token Structure

### Access Token Payload
```json
{
  "sub": "uuid-123",
  "username": "john.doe@example.com",
  "role": "user",
  "iat": 1640000000,
  "exp": 1640003600
}
```

### Refresh Token Payload
```json
{
  "sub": "uuid-123",
  "type": "refresh",
  "iat": 1640000000,
  "exp": 1647776000
}
```

---

## Security Considerations

1. **Password Hashing:** Use bcrypt with salt rounds >= 10
2. **JWT Secret:** Store in environment variables, rotate regularly
3. **Token Expiry:**
   - Access token: 1 hour
   - Refresh token: 90 days
4. **Rate Limiting:** Max 5 login attempts per minute per IP
5. **Account Lockout:** Lock account after 5 failed attempts (15 min cooldown)
6. **HTTPS Only:** All login requests must use TLS

---

## Error Codes

| Code | Description |
|------|-------------|
| `AUTH_FAILED` | Invalid username or password |
| `ACCOUNT_LOCKED` | Too many failed attempts |
| `ACCOUNT_DISABLED` | User account is disabled |
| `RATE_LIMIT_EXCEEDED` | Too many requests |
