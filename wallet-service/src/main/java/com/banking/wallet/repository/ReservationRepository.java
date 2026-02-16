package com.banking.wallet.repository;

import com.banking.wallet.entity.Reservation;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

/**
 * Reservation Repository
 * Data access layer for Reservation entity
 */
@Repository
public interface ReservationRepository extends JpaRepository<Reservation, Long> {

    /**
     * Find reservation by reference
     *
     * @param referenceType reference type (PAYMENT, etc.)
     * @param referenceId reference ID
     * @return Optional<Reservation>
     */
    Optional<Reservation> findByReferenceTypeAndReferenceId(String referenceType, String referenceId);

    /**
     * Get all active reservations for a wallet
     *
     * @param walletId wallet ID
     * @param status reservation status
     * @return List of reservations
     */
    List<Reservation> findByWalletIdAndStatus(Long walletId, Reservation.ReservationStatus status);

    /**
     * Calculate total reserved amount for a wallet
     *
     * @param walletId wallet ID
     * @param status reservation status (ACTIVE)
     * @return total reserved amount
     */
    @Query("SELECT COALESCE(SUM(r.amount), 0) FROM Reservation r WHERE r.walletId = :walletId AND r.status = :status")
    BigDecimal calculateTotalReserved(@Param("walletId") Long walletId, @Param("status") Reservation.ReservationStatus status);
}
