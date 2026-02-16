package com.banking.auth.service;

import com.banking.auth.dto.AuthResponse;
import com.banking.auth.dto.LoginRequest;
import com.banking.auth.dto.RefreshTokenRequest;
import com.banking.auth.dto.RegisterRequest;
import com.banking.auth.entity.AuditLog;
import com.banking.auth.entity.RefreshToken;
import com.banking.auth.entity.User;
import com.banking.auth.exception.AuthenticationException;
import com.banking.auth.exception.ResourceNotFoundException;
import com.banking.auth.repository.AuditLogRepository;
import com.banking.auth.repository.RefreshTokenRepository;
import com.banking.auth.repository.UserRepository;
import com.banking.auth.security.JwtUtil;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;

/**
 * Auth Service Implementation
 * Implements authentication business logic
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class AuthServiceImpl implements AuthService {

    private final UserRepository userRepository;
    private final AuditLogRepository auditLogRepository;
    private final RefreshTokenRepository refreshTokenRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtUtil jwtUtil;

    @Override
    @Transactional
    public AuthResponse register(RegisterRequest request, String ipAddress, String userAgent) {
        log.info("Registering new user: {}", request.getEmail());

        // Check if email already exists
        if (userRepository.existsByEmail(request.getEmail())) {
            log.warn("Registration failed: Email already exists - {}", request.getEmail());
            logAuditEvent(null, "REGISTER", "FAILED", ipAddress, userAgent, "Email already exists");
            throw new AuthenticationException("Email already exists");
        }

        // Create user
        User user = User.builder()
                .email(request.getEmail())
                .passwordHash(passwordEncoder.encode(request.getPassword()))
                .firstName(request.getFirstName())
                .lastName(request.getLastName())
                .role(User.Role.USER)
                .isActive(true)
                .build();

        user = userRepository.save(user);
        log.info("User registered successfully: {} (ID: {})", user.getEmail(), user.getId());

        // Log audit event
        logAuditEvent(user.getId(), "REGISTER", "SUCCESS", ipAddress, userAgent, null);

        // Generate tokens
        return generateAuthResponse(user);
    }

    @Override
    @Transactional
    public AuthResponse login(LoginRequest request, String ipAddress, String userAgent) {
        log.info("Login attempt for user: {}", request.getEmail());

        // Find user by email
        User user = userRepository.findByEmail(request.getEmail())
                .orElseThrow(() -> {
                    log.warn("Login failed: User not found - {}", request.getEmail());
                    logAuditEvent(null, "LOGIN", "FAILED", ipAddress, userAgent, "User not found");
                    return new AuthenticationException("Invalid email or password");
                });

        // Check if user is active
        if (!user.getIsActive()) {
            log.warn("Login failed: User account is inactive - {}", request.getEmail());
            logAuditEvent(user.getId(), "LOGIN", "FAILED", ipAddress, userAgent, "Account inactive");
            throw new AuthenticationException("Account is inactive");
        }

        // Verify password
        if (!passwordEncoder.matches(request.getPassword(), user.getPasswordHash())) {
            log.warn("Login failed: Invalid password for user - {}", request.getEmail());
            logAuditEvent(user.getId(), "LOGIN", "FAILED", ipAddress, userAgent, "Invalid password");
            throw new AuthenticationException("Invalid email or password");
        }

        log.info("Login successful for user: {} (ID: {})", user.getEmail(), user.getId());

        // Log successful login
        logAuditEvent(user.getId(), "LOGIN", "SUCCESS", ipAddress, userAgent, null);

        // Generate tokens
        return generateAuthResponse(user);
    }

    @Override
    @Transactional
    public AuthResponse refreshToken(RefreshTokenRequest request) {
        log.info("Refreshing access token");

        // Validate refresh token
        if (!jwtUtil.validateToken(request.getRefreshToken())) {
            log.warn("Refresh token validation failed");
            throw new AuthenticationException("Invalid refresh token");
        }

        // Find refresh token in database
        RefreshToken refreshToken = refreshTokenRepository.findByToken(request.getRefreshToken())
                .orElseThrow(() -> {
                    log.warn("Refresh token not found in database");
                    return new AuthenticationException("Invalid refresh token");
                });

        // Check if token is valid (not revoked, not expired)
        if (!refreshToken.isValid()) {
            log.warn("Refresh token is invalid or expired");
            throw new AuthenticationException("Refresh token is invalid or expired");
        }

        // Get user
        User user = userRepository.findById(refreshToken.getUserId())
                .orElseThrow(() -> new ResourceNotFoundException("User not found"));

        // Check if user is active
        if (!user.getIsActive()) {
            log.warn("Refresh token: User account is inactive - {}", user.getEmail());
            throw new AuthenticationException("Account is inactive");
        }

        log.info("Access token refreshed successfully for user: {} (ID: {})", user.getEmail(), user.getId());

        // Generate new tokens
        return generateAuthResponse(user);
    }

    @Override
    @Transactional
    public void logout(String token) {
        log.info("Logging out user");

        // Find and revoke refresh token
        refreshTokenRepository.findByToken(token).ifPresent(refreshToken -> {
            refreshToken.setIsRevoked(true);
            refreshTokenRepository.save(refreshToken);
            log.info("Refresh token revoked for user ID: {}", refreshToken.getUserId());
        });
    }

    /**
     * Generate AuthResponse with access and refresh tokens
     */
    private AuthResponse generateAuthResponse(User user) {
        // Generate tokens
        String accessToken = jwtUtil.generateAccessToken(user);
        String refreshToken = jwtUtil.generateRefreshToken(user);

        // Save refresh token to database
        RefreshToken refreshTokenEntity = RefreshToken.builder()
                .userId(user.getId())
                .token(refreshToken)
                .expiresAt(LocalDateTime.now().plusSeconds(jwtUtil.getRefreshTokenExpiration() / 1000))
                .isRevoked(false)
                .build();

        refreshTokenRepository.save(refreshTokenEntity);

        // Build user info
        AuthResponse.UserInfo userInfo = AuthResponse.UserInfo.builder()
                .id(user.getId())
                .email(user.getEmail())
                .firstName(user.getFirstName())
                .lastName(user.getLastName())
                .role(user.getRole().name())
                .build();

        // Build response
        return AuthResponse.builder()
                .accessToken(accessToken)
                .refreshToken(refreshToken)
                .tokenType("Bearer")
                .expiresIn(jwtUtil.getAccessTokenExpirationInSeconds())
                .user(userInfo)
                .build();
    }

    /**
     * Log audit event
     */
    private void logAuditEvent(Long userId, String action, String status, String ipAddress, String userAgent, String errorMessage) {
        AuditLog auditLog = AuditLog.builder()
                .userId(userId)
                .action(action)
                .status(status)
                .ipAddress(ipAddress)
                .userAgent(userAgent)
                .errorMessage(errorMessage)
                .build();

        auditLogRepository.save(auditLog);
    }
}
