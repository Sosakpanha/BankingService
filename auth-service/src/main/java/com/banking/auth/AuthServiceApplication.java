package com.banking.auth;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/**
 * Auth Service Application
 * Handles user authentication and authorization
 *
 * Responsibilities:
 * - User registration
 * - User login (JWT token generation)
 * - Token refresh
 * - Password hashing (BCrypt)
 * - Role-based access control (RBAC)
 * - Audit logging
 */
@SpringBootApplication
public class AuthServiceApplication {

    public static void main(String[] args) {
        SpringApplication.run(AuthServiceApplication.class, args);
    }
}
