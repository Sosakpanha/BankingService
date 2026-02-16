-- Create transaction_reports table for aggregated analytics
CREATE TABLE transaction_reports (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    report_date DATE NOT NULL,
    total_transactions BIGINT DEFAULT 0,
    total_volume DECIMAL(19,4) DEFAULT 0,
    successful_transactions BIGINT DEFAULT 0,
    failed_transactions BIGINT DEFAULT 0,
    total_fees DECIMAL(19,4) DEFAULT 0,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    UNIQUE KEY uk_report_date (report_date),
    INDEX idx_report_date (report_date),
    INDEX idx_created_at (created_at)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- Create wallet_snapshots table for daily balance tracking
CREATE TABLE wallet_snapshots (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    wallet_id BIGINT NOT NULL,
    snapshot_date DATE NOT NULL,
    balance DECIMAL(19,4) NOT NULL,
    total_credits DECIMAL(19,4) DEFAULT 0,
    total_debits DECIMAL(19,4) DEFAULT 0,
    transaction_count BIGINT DEFAULT 0,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    UNIQUE KEY uk_wallet_snapshot (wallet_id, snapshot_date),
    INDEX idx_wallet_id (wallet_id),
    INDEX idx_snapshot_date (snapshot_date)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- Create user_activity_reports table for user analytics
CREATE TABLE user_activity_reports (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    user_id BIGINT NOT NULL,
    report_date DATE NOT NULL,
    login_count INT DEFAULT 0,
    transaction_count INT DEFAULT 0,
    total_sent DECIMAL(19,4) DEFAULT 0,
    total_received DECIMAL(19,4) DEFAULT 0,
    last_activity_at TIMESTAMP NULL,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    UNIQUE KEY uk_user_report (user_id, report_date),
    INDEX idx_user_id (user_id),
    INDEX idx_report_date (report_date)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;
