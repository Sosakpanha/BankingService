package com.banking.auth.repository;

import com.banking.auth.entity.RefreshToken;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.Optional;

/**
 * Refresh Token Repository
 * Data access layer for RefreshToken entity
 */
@Repository
public interface RefreshTokenRepository extends JpaRepository<RefreshToken, Long> {

    /**
     * Find refresh token by token string
     *
     * @param token token string
     * @return Optional<RefreshToken>
     */
    Optional<RefreshToken> findByToken(String token);

    /**
     * Delete all expired tokens
     *
     * @param now current timestamp
     */
    void deleteByExpiresAtBefore(LocalDateTime now);

    /**
     * Delete all tokens for a user
     *
     * @param userId user ID
     */
    void deleteByUserId(Long userId);
}
