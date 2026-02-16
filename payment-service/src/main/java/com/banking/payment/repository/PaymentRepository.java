package com.banking.payment.repository;

import com.banking.payment.entity.Payment;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;

/**
 * Payment Repository
 */
@Repository
public interface PaymentRepository extends JpaRepository<Payment, Long> {

    /**
     * Find payment by idempotency key
     *
     * @param idempotencyKey idempotency key
     * @return Optional<Payment>
     */
    Optional<Payment> findByIdempotencyKey(String idempotencyKey);

    /**
     * Check if payment exists with idempotency key
     *
     * @param idempotencyKey idempotency key
     * @return true if exists
     */
    boolean existsByIdempotencyKey(String idempotencyKey);
}
