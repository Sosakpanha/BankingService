package com.banking.auth.service;

import com.banking.auth.dto.AuthResponse;
import com.banking.auth.dto.LoginRequest;
import com.banking.auth.dto.RefreshTokenRequest;
import com.banking.auth.dto.RegisterRequest;

/**
 * Auth Service Interface
 * Defines authentication business logic operations
 */
public interface AuthService {

    /**
     * Register a new user
     *
     * @param request RegisterRequest
     * @return AuthResponse with tokens
     */
    AuthResponse register(RegisterRequest request, String ipAddress, String userAgent);

    /**
     * Login a user
     *
     * @param request LoginRequest
     * @param ipAddress client IP address
     * @param userAgent client user agent
     * @return AuthResponse with tokens
     */
    AuthResponse login(LoginRequest request, String ipAddress, String userAgent);

    /**
     * Refresh access token using refresh token
     *
     * @param request RefreshTokenRequest
     * @return AuthResponse with new tokens
     */
    AuthResponse refreshToken(RefreshTokenRequest request);

    /**
     * Logout a user (revoke refresh token)
     *
     * @param refreshToken refresh token to revoke
     */
    void logout(String refreshToken);
}
