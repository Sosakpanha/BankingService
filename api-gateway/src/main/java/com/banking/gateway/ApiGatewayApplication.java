package com.banking.gateway;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/**
 * API Gateway Application
 * Single entry point for all client requests to Banking Microservices
 *
 * Responsibilities:
 * - Route requests to appropriate microservices
 * - JWT authentication and validation
 * - Rate limiting per user and IP
 * - Request/response logging
 * - CORS configuration
 */
@SpringBootApplication
public class ApiGatewayApplication {

    public static void main(String[] args) {
        SpringApplication.run(ApiGatewayApplication.class, args);
    }
}
