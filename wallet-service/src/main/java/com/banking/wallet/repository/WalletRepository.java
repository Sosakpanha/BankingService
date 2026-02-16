package com.banking.wallet.repository;

import com.banking.wallet.entity.Wallet;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;

/**
 * Wallet Repository
 * Data access layer for Wallet entity
 */
@Repository
public interface WalletRepository extends JpaRepository<Wallet, Long> {

    /**
     * Find wallet by user ID
     *
     * @param userId user ID
     * @return Optional<Wallet>
     */
    Optional<Wallet> findByUserId(Long userId);

    /**
     * Check if wallet exists for user
     *
     * @param userId user ID
     * @return true if exists
     */
    boolean existsByUserId(Long userId);
}
