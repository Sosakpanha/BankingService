package com.banking.wallet.service;

import com.banking.wallet.dto.CreateWalletRequest;
import com.banking.wallet.dto.DepositRequest;
import com.banking.wallet.dto.TransactionHistoryResponse;
import com.banking.wallet.dto.WalletResponse;
import com.banking.wallet.entity.LedgerEntry;
import com.banking.wallet.entity.Reservation;
import com.banking.wallet.entity.Wallet;
import com.banking.wallet.exception.InsufficientBalanceException;
import com.banking.wallet.exception.ResourceNotFoundException;
import com.banking.wallet.exception.WalletException;
import com.banking.wallet.repository.LedgerEntryRepository;
import com.banking.wallet.repository.ReservationRepository;
import com.banking.wallet.repository.WalletRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.stream.Collectors;

/**
 * Wallet Service Implementation
 * Implements ledger-based accounting
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class WalletServiceImpl implements WalletService {

    private final WalletRepository walletRepository;
    private final LedgerEntryRepository ledgerEntryRepository;
    private final ReservationRepository reservationRepository;

    @Override
    @Transactional
    public WalletResponse createWallet(CreateWalletRequest request) {
        log.info("Creating wallet for user: {}", request.getUserId());

        // Check if wallet already exists
        if (walletRepository.existsByUserId(request.getUserId())) {
            throw new WalletException("Wallet already exists for user: " + request.getUserId());
        }

        // Create wallet
        Wallet wallet = Wallet.builder()
                .userId(request.getUserId())
                .currency(request.getCurrency())
                .isActive(true)
                .build();

        wallet = walletRepository.save(wallet);
        log.info("Wallet created: {} for user: {}", wallet.getId(), request.getUserId());

        return buildWalletResponse(wallet);
    }

    @Override
    public WalletResponse getWallet(Long walletId) {
        Wallet wallet = walletRepository.findById(walletId)
                .orElseThrow(() -> new ResourceNotFoundException("Wallet not found: " + walletId));

        return buildWalletResponse(wallet);
    }

    @Override
    public WalletResponse getWalletByUserId(Long userId) {
        Wallet wallet = walletRepository.findByUserId(userId)
                .orElseThrow(() -> new ResourceNotFoundException("Wallet not found for user: " + userId));

        return buildWalletResponse(wallet);
    }

    @Override
    @Transactional
    public WalletResponse deposit(Long walletId, DepositRequest request) {
        log.info("Depositing {} to wallet: {}", request.getAmount(), walletId);

        Wallet wallet = walletRepository.findById(walletId)
                .orElseThrow(() -> new ResourceNotFoundException("Wallet not found: " + walletId));

        // Create credit ledger entry
        credit(walletId, request.getAmount(), "DEPOSIT", null, request.getDescription());

        return buildWalletResponse(wallet);
    }

    @Override
    @Transactional
    public void debit(Long walletId, BigDecimal amount, String referenceType, String referenceId, String description) {
        log.info("Debiting {} from wallet: {} (ref: {}:{})", amount, walletId, referenceType, referenceId);

        // Validate wallet exists
        Wallet wallet = walletRepository.findById(walletId)
                .orElseThrow(() -> new ResourceNotFoundException("Wallet not found: " + walletId));

        if (!wallet.getIsActive()) {
            throw new WalletException("Wallet is not active: " + walletId);
        }

        // Calculate current balance
        BigDecimal currentBalance = ledgerEntryRepository.calculateBalance(walletId);
        BigDecimal newBalance = currentBalance.subtract(amount);

        // Check sufficient balance
        if (newBalance.compareTo(BigDecimal.ZERO) < 0) {
            throw new InsufficientBalanceException(
                    String.format("Insufficient balance. Current: %s, Required: %s", currentBalance, amount)
            );
        }

        // Create debit ledger entry (negative amount)
        LedgerEntry entry = LedgerEntry.builder()
                .walletId(walletId)
                .entryType(LedgerEntry.EntryType.DEBIT)
                .amount(amount.negate())  // Negative for debit
                .balanceAfter(newBalance)
                .referenceType(referenceType)
                .referenceId(referenceId)
                .description(description)
                .build();

        ledgerEntryRepository.save(entry);
        log.info("Debit entry created: {} (new balance: {})", entry.getId(), newBalance);
    }

    @Override
    @Transactional
    public void credit(Long walletId, BigDecimal amount, String referenceType, String referenceId, String description) {
        log.info("Crediting {} to wallet: {} (ref: {}:{})", amount, walletId, referenceType, referenceId);

        // Validate wallet exists
        Wallet wallet = walletRepository.findById(walletId)
                .orElseThrow(() -> new ResourceNotFoundException("Wallet not found: " + walletId));

        if (!wallet.getIsActive()) {
            throw new WalletException("Wallet is not active: " + walletId);
        }

        // Calculate new balance
        BigDecimal currentBalance = ledgerEntryRepository.calculateBalance(walletId);
        BigDecimal newBalance = currentBalance.add(amount);

        // Create credit ledger entry (positive amount)
        LedgerEntry entry = LedgerEntry.builder()
                .walletId(walletId)
                .entryType(LedgerEntry.EntryType.CREDIT)
                .amount(amount)  // Positive for credit
                .balanceAfter(newBalance)
                .referenceType(referenceType)
                .referenceId(referenceId)
                .description(description)
                .build();

        ledgerEntryRepository.save(entry);
        log.info("Credit entry created: {} (new balance: {})", entry.getId(), newBalance);
    }

    @Override
    @Transactional
    public void reserveFunds(Long walletId, BigDecimal amount, String referenceType, String referenceId) {
        log.info("Reserving {} from wallet: {} (ref: {}:{})", amount, walletId, referenceType, referenceId);

        // Validate wallet exists
        Wallet wallet = walletRepository.findById(walletId)
                .orElseThrow(() -> new ResourceNotFoundException("Wallet not found: " + walletId));

        if (!wallet.getIsActive()) {
            throw new WalletException("Wallet is not active: " + walletId);
        }

        // Calculate available balance
        BigDecimal balance = ledgerEntryRepository.calculateBalance(walletId);
        BigDecimal reserved = reservationRepository.calculateTotalReserved(walletId, Reservation.ReservationStatus.ACTIVE);
        BigDecimal availableBalance = balance.subtract(reserved);

        // Check sufficient available balance
        if (availableBalance.compareTo(amount) < 0) {
            throw new InsufficientBalanceException(
                    String.format("Insufficient available balance. Available: %s, Required: %s", availableBalance, amount)
            );
        }

        // Create reservation
        Reservation reservation = Reservation.builder()
                .walletId(walletId)
                .amount(amount)
                .referenceType(referenceType)
                .referenceId(referenceId)
                .status(Reservation.ReservationStatus.ACTIVE)
                .build();

        reservationRepository.save(reservation);
        log.info("Funds reserved: {} (amount: {})", reservation.getId(), amount);
    }

    @Override
    @Transactional
    public void releaseReservation(String referenceType, String referenceId) {
        log.info("Releasing reservation: {}:{}", referenceType, referenceId);

        Reservation reservation = reservationRepository.findByReferenceTypeAndReferenceId(referenceType, referenceId)
                .orElseThrow(() -> new ResourceNotFoundException("Reservation not found: " + referenceType + ":" + referenceId));

        reservation.release();
        reservationRepository.save(reservation);
        log.info("Reservation released: {}", reservation.getId());
    }

    @Override
    public TransactionHistoryResponse getTransactionHistory(Long walletId, Pageable pageable) {
        // Validate wallet exists
        walletRepository.findById(walletId)
                .orElseThrow(() -> new ResourceNotFoundException("Wallet not found: " + walletId));

        // Get paginated ledger entries
        Page<LedgerEntry> page = ledgerEntryRepository.findByWalletIdOrderByCreatedAtDesc(walletId, pageable);

        // Get current balance
        BigDecimal currentBalance = ledgerEntryRepository.calculateBalance(walletId);

        // Build response
        return TransactionHistoryResponse.builder()
                .walletId(walletId)
                .currentBalance(currentBalance)
                .transactions(page.getContent().stream()
                        .map(this::buildTransactionDto)
                        .collect(Collectors.toList()))
                .totalPages(page.getTotalPages())
                .totalElements(page.getTotalElements())
                .build();
    }

    /**
     * Build WalletResponse from Wallet entity
     */
    private WalletResponse buildWalletResponse(Wallet wallet) {
        // Calculate balance from ledger
        BigDecimal balance = ledgerEntryRepository.calculateBalance(wallet.getId());

        // Calculate reserved amount
        BigDecimal reserved = reservationRepository.calculateTotalReserved(
                wallet.getId(), Reservation.ReservationStatus.ACTIVE
        );

        // Calculate available balance
        BigDecimal availableBalance = balance.subtract(reserved);

        return WalletResponse.builder()
                .id(wallet.getId())
                .userId(wallet.getUserId())
                .currency(wallet.getCurrency())
                .balance(balance)
                .availableBalance(availableBalance)
                .reservedAmount(reserved)
                .isActive(wallet.getIsActive())
                .createdAt(wallet.getCreatedAt())
                .updatedAt(wallet.getUpdatedAt())
                .build();
    }

    /**
     * Build TransactionDto from LedgerEntry
     */
    private TransactionHistoryResponse.TransactionDto buildTransactionDto(LedgerEntry entry) {
        return TransactionHistoryResponse.TransactionDto.builder()
                .id(entry.getId())
                .type(entry.getEntryType().name())
                .amount(entry.getAmount())
                .balanceAfter(entry.getBalanceAfter())
                .referenceType(entry.getReferenceType())
                .referenceId(entry.getReferenceId())
                .description(entry.getDescription())
                .createdAt(entry.getCreatedAt())
                .build();
    }
}
