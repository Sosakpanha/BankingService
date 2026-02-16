# Auth Service - Banking Microservices

User authentication and authorization service with JWT token generation.

## Overview

The Auth Service handles:
- **User Registration** - Create new user accounts
- **User Login** - Authenticate users and generate JWT tokens
- **Token Refresh** - Renew access tokens using refresh tokens
- **Audit Logging** - Track all authentication events
- **Password Security** - BCrypt hashing with 10 rounds

## Technology Stack

- **Spring Boot 3.2.0**
- **Spring Data JPA**
- **Spring Security** (BCrypt password encoding)
- **MySQL 8.0**
- **JWT (JJWT 0.12.3)**
- **Flyway** (database migrations)

## Port & Database

- **Service Port:** 8081
- **Database:** MySQL on port 3306
- **Database Name:** `auth_db`
- **Credentials:** `auth_user / auth_password`

## Database Schema

### Users Table
```sql
CREATE TABLE users (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    email VARCHAR(255) NOT NULL UNIQUE,
    password_hash VARCHAR(255) NOT NULL,
    first_name VARCHAR(100) NOT NULL,
    last_name VARCHAR(100) NOT NULL,
    role VARCHAR(20) NOT NULL DEFAULT 'USER',
    is_active BOOLEAN NOT NULL DEFAULT TRUE,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP
);
```

### Audit Logs Table
```sql
CREATE TABLE audit_logs (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    user_id BIGINT,
    action VARCHAR(50) NOT NULL,
    ip_address VARCHAR(45),
    user_agent VARCHAR(255),
    status VARCHAR(20) NOT NULL,
    error_message TEXT,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
);
```

### Refresh Tokens Table
```sql
CREATE TABLE refresh_tokens (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    user_id BIGINT NOT NULL,
    token VARCHAR(500) NOT NULL UNIQUE,
    expires_at TIMESTAMP NOT NULL,
    is_revoked BOOLEAN NOT NULL DEFAULT FALSE,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
);
```

## API Endpoints

### Register User (Public)
```http
POST /api/v1/auth/register
Content-Type: application/json

{
  "email": "john.doe@example.com",
  "password": "SecurePass123!",
  "firstName": "John",
  "lastName": "Doe"
}
```

**Response (201 Created):**
```json
{
  "accessToken": "eyJhbGciOiJIUzI1NiIsInR5cCI6IkpXVCJ9...",
  "refreshToken": "eyJhbGciOiJIUzI1NiIsInR5cCI6IkpXVCJ9...",
  "tokenType": "Bearer",
  "expiresIn": 3600,
  "user": {
    "id": 1,
    "email": "john.doe@example.com",
    "firstName": "John",
    "lastName": "Doe",
    "role": "USER"
  }
}
```

### Login (Public)
```http
POST /api/v1/auth/login
Content-Type: application/json

{
  "email": "john.doe@example.com",
  "password": "SecurePass123!"
}
```

**Response (200 OK):**
Same as register response.

### Refresh Token (Public)
```http
POST /api/v1/auth/refresh
Content-Type: application/json

{
  "refreshToken": "eyJhbGciOiJIUzI1NiIsInR5cCI6IkpXVCJ9..."
}
```

**Response (200 OK):**
Returns new access token and refresh token.

### Logout
```http
POST /api/v1/auth/logout
Content-Type: application/json

{
  "refreshToken": "eyJhbGciOiJIUzI1NiIsInR5cCI6IkpXVCJ9..."
}
```

**Response (200 OK):**
No content. Revokes the refresh token.

## JWT Token Structure

### Access Token (1 hour expiration)
```json
{
  "sub": "john.doe@example.com",
  "userId": "1",
  "role": "USER",
  "iat": 1640000000,
  "exp": 1640003600
}
```

### Refresh Token (30 days expiration)
```json
{
  "sub": "john.doe@example.com",
  "userId": "1",
  "type": "refresh",
  "iat": 1640000000,
  "exp": 1642592000
}
```

## Security Features

### Password Hashing
- **Algorithm:** BCrypt
- **Rounds:** 10
- **Never stored in plain text**

### Audit Logging
All authentication events are logged:
- User registration (SUCCESS/FAILED)
- Login attempts (SUCCESS/FAILED)
- IP address and user agent tracked

### Token Security
- **Access tokens:** Short-lived (1 hour)
- **Refresh tokens:** Stored in database, can be revoked
- **Tokens signed with HMAC-SHA256**

## Running the Service

### Prerequisites
- Java 17+
- Maven 3.6+
- MySQL running on `localhost:3306`

### Start the Service
```bash
cd auth-service
mvn clean install
mvn spring-boot:run
```

### Verify Service is Running
```bash
curl http://localhost:8081/actuator/health

# Expected response:
{
  "status": "UP"
}
```

## Testing with cURL

### Register a User
```bash
curl -X POST http://localhost:8081/api/v1/auth/register \
  -H "Content-Type: application/json" \
  -d '{
    "email": "test@example.com",
    "password": "Password123!",
    "firstName": "Test",
    "lastName": "User"
  }'
```

### Login
```bash
curl -X POST http://localhost:8081/api/v1/auth/login \
  -H "Content-Type: application/json" \
  -d '{
    "email": "test@example.com",
    "password": "Password123!"
  }'
```

### Refresh Token
```bash
curl -X POST http://localhost:8081/api/v1/auth/refresh \
  -H "Content-Type: application/json" \
  -d '{
    "refreshToken": "your-refresh-token-here"
  }'
```

## Error Handling

### Validation Error (400 Bad Request)
```json
{
  "timestamp": "2024-01-15T10:30:00",
  "status": 400,
  "error": "Validation Failed",
  "message": "Invalid request parameters",
  "fieldErrors": {
    "email": "Email must be valid",
    "password": "Password must be between 8 and 100 characters"
  }
}
```

### Authentication Error (401 Unauthorized)
```json
{
  "timestamp": "2024-01-15T10:30:00",
  "status": 401,
  "error": "Unauthorized",
  "message": "Invalid email or password"
}
```

## Configuration

Key configuration in `application.yml`:

```yaml
server:
  port: 8081

spring:
  datasource:
    url: jdbc:mysql://localhost:3306/auth_db
    username: auth_user
    password: auth_password

jwt:
  secret: your-secret-key-here
  access-token-expiration: 3600000    # 1 hour
  refresh-token-expiration: 2592000000 # 30 days
```

## Flyway Migrations

Database schema is managed by Flyway:
- **Location:** `src/main/resources/db/migration`
- **Files:** `V1__Create_users_table.sql`
- **Automatic:** Migrations run on application startup

## Integration with API Gateway

The Auth Service is accessed through the API Gateway:

```
Client → API Gateway (8080) → Auth Service (8081)
```

**Gateway routes:**
- `POST /api/v1/auth/register` → auth-service:8081
- `POST /api/v1/auth/login` → auth-service:8081
- `POST /api/v1/auth/refresh` → auth-service:8081

**Gateway validates tokens generated by this service.**

## Architecture

```
Controller Layer (REST API)
    ↓
Service Layer (Business Logic)
    ↓
Repository Layer (Data Access)
    ↓
Database (MySQL)
```

## Clean Architecture Principles

- **Single Responsibility:** Each class has one responsibility
- **Dependency Inversion:** Depend on interfaces, not implementations
- **Separation of Concerns:** Controller → Service → Repository

## Next Steps

1. Start infrastructure: `cd ../infrastructure && ./start.sh`
2. Start this service: `mvn spring-boot:run`
3. Test registration endpoint
4. Start other services (wallet, payment, etc.)
5. Access via API Gateway: `http://localhost:8080`

## Monitoring

- **Health Check:** `http://localhost:8081/actuator/health`
- **Metrics:** `http://localhost:8081/actuator/metrics`
- **Info:** `http://localhost:8081/actuator/info`
