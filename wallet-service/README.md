# Wallet Service - Banking Microservices

Wallet balance management using **ledger-based accounting** (bank-grade approach).

## Overview

The Wallet Service manages user wallet balances using immutable ledger entries instead of storing balances directly.

**Key Design Principle:**
```
Balance = SUM(ledger_entries.amount) WHERE wallet_id = X
```

This approach:
- ✅ Ensures data integrity
- ✅ Provides complete audit trail
- ✅ Makes balance tampering impossible
- ✅ Enables time-based balance queries
- ✅ Used by real banks worldwide

## Technology Stack

- **Spring Boot 3.2.0**
- **Spring Data JPA**
- **MySQL 8.0**
- **Spring AMQP** (RabbitMQ consumer)
- **Flyway** (database migrations)

## Port & Database

- **Service Port:** 8082
- **Database:** MySQL on port 3307
- **Database Name:** `wallet_db`
- **Credentials:** `wallet_user / wallet_password`

## Database Schema

### Wallets Table
```sql
CREATE TABLE wallets (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    user_id BIGINT NOT NULL UNIQUE,
    currency VARCHAR(3) NOT NULL DEFAULT 'USD',
    is_active BOOLEAN NOT NULL DEFAULT TRUE,
    created_at TIMESTAMP,
    updated_at TIMESTAMP
);
```

### Ledger Entries Table (IMMUTABLE)
```sql
CREATE TABLE ledger_entries (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    wallet_id BIGINT NOT NULL,
    entry_type VARCHAR(20) NOT NULL,  -- CREDIT or DEBIT
    amount DECIMAL(19,4) NOT NULL,    -- Positive for CREDIT, negative for DEBIT
    balance_after DECIMAL(19,4) NOT NULL,
    reference_type VARCHAR(50),
    reference_id VARCHAR(255),
    description TEXT,
    created_at TIMESTAMP
);
```

**CRITICAL:** Ledger entries are **NEVER updated or deleted**.

### Reservations Table
```sql
CREATE TABLE reservations (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    wallet_id BIGINT NOT NULL,
    amount DECIMAL(19,4) NOT NULL,
    reference_type VARCHAR(50) NOT NULL,
    reference_id VARCHAR(255) NOT NULL,
    status VARCHAR(20) NOT NULL,  -- ACTIVE or RELEASED
    created_at TIMESTAMP,
    released_at TIMESTAMP
);
```

## API Endpoints

### Create Wallet
```http
POST /api/v1/wallets
Content-Type: application/json

{
  "userId": 123,
  "currency": "USD"
}
```

**Response (201 Created):**
```json
{
  "id": 1,
  "userId": 123,
  "currency": "USD",
  "balance": 0.00,
  "availableBalance": 0.00,
  "reservedAmount": 0.00,
  "isActive": true,
  "createdAt": "2024-01-15T10:30:00",
  "updatedAt": "2024-01-15T10:30:00"
}
```

### Get Wallet
```http
GET /api/v1/wallets/{id}
```

### Get Wallet by User ID
```http
GET /api/v1/wallets/user/{userId}
```

### Get Balance
```http
GET /api/v1/wallets/{id}/balance
```

**Response:**
```json
{
  "walletId": 1,
  "balance": 1000.00,
  "availableBalance": 900.00,
  "reservedAmount": 100.00,
  "currency": "USD"
}
```

### Deposit Money
```http
POST /api/v1/wallets/{id}/deposit
Content-Type: application/json

{
  "amount": 500.00,
  "description": "Initial deposit"
}
```

### Get Transaction History
```http
GET /api/v1/wallets/{id}/transactions?page=0&size=20
```

**Response:**
```json
{
  "walletId": 1,
  "currentBalance": 1000.00,
  "transactions": [
    {
      "id": 5,
      "type": "CREDIT",
      "amount": 500.00,
      "balanceAfter": 1000.00,
      "referenceType": "DEPOSIT",
      "referenceId": null,
      "description": "Initial deposit",
      "createdAt": "2024-01-15T10:30:00"
    },
    {
      "id": 4,
      "type": "DEBIT",
      "amount": -100.00,
      "balanceAfter": 500.00,
      "referenceType": "PAYMENT",
      "referenceId": "payment-123",
      "description": "Payment to John Doe",
      "createdAt": "2024-01-15T09:30:00"
    }
  ],
  "totalPages": 1,
  "totalElements": 2
}
```

## Ledger-Based Accounting

### How It Works

1. **No stored balance** - Balance is calculated on-the-fly
2. **Immutable entries** - Entries are never updated or deleted
3. **Amount sign convention:**
   - CREDIT (add money): `amount > 0`
   - DEBIT (remove money): `amount < 0`

### Balance Calculation
```sql
SELECT SUM(amount) FROM ledger_entries WHERE wallet_id = 1;
-- Result: 1000.00
```

### Available Balance
```
availableBalance = balance - reservedAmount
```

### Example Ledger
```
| ID | Type   | Amount  | Balance After | Description        |
|----|--------|---------|---------------|--------------------|
| 1  | CREDIT | +500.00 | 500.00        | Initial deposit    |
| 2  | DEBIT  | -100.00 | 400.00        | Payment sent       |
| 3  | CREDIT | +200.00 | 600.00        | Received payment   |
| 4  | DEBIT  | -50.00  | 550.00        | Transfer out       |
```

**Current Balance:** SUM(500, -100, 200, -50) = **550.00**

## Balance Reservations

Used for pending payments:

1. **Reserve funds** - Hold amount from sender
2. **Process payment** - Actual transfer
3. **Release reservation** - Free held funds

```java
// Reserve $100 for payment
reserveFunds(walletId, 100.00, "PAYMENT", "payment-123");

// Later: Release reservation
releaseReservation("PAYMENT", "payment-123");
```

**Effect on balances:**
- `balance`: Unchanged (no ledger entry yet)
- `reservedAmount`: +100.00
- `availableBalance`: -100.00

## Internal API (Used by Payment Service)

These endpoints are NOT exposed through API Gateway:

### Debit Wallet
```java
walletService.debit(
    walletId,
    amount,
    "PAYMENT",
    paymentId,
    "Payment to John Doe"
);
```

### Credit Wallet
```java
walletService.credit(
    walletId,
    amount,
    "PAYMENT",
    paymentId,
    "Payment from Jane Smith"
);
```

### Reserve Funds
```java
walletService.reserveFunds(
    walletId,
    amount,
    "PAYMENT",
    paymentId
);
```

### Release Reservation
```java
walletService.releaseReservation("PAYMENT", paymentId);
```

## Business Rules

1. **Wallet Creation**
   - One wallet per user
   - Initial balance is 0
   - Currency defaults to USD

2. **Deposits**
   - Amount must be > 0
   - Creates CREDIT ledger entry
   - Balance updated immediately

3. **Debits** (from Payment Service)
   - Check sufficient available balance
   - Available = balance - reserved
   - Creates DEBIT ledger entry (negative amount)

4. **Reservations**
   - Hold funds for pending transactions
   - Released when transaction completes/fails
   - Prevents double-spending

## Error Handling

### Insufficient Balance (400 Bad Request)
```json
{
  "timestamp": "2024-01-15T10:30:00",
  "status": 400,
  "error": "Insufficient Balance",
  "message": "Insufficient balance. Current: 100.00, Required: 500.00"
}
```

### Wallet Not Found (404 Not Found)
```json
{
  "timestamp": "2024-01-15T10:30:00",
  "status": 404,
  "error": "Not Found",
  "message": "Wallet not found: 123"
}
```

## Running the Service

### Prerequisites
- Java 17+
- Maven 3.6+
- MySQL running on `localhost:3307`

### Start the Service
```bash
cd wallet-service
mvn clean install
mvn spring-boot:run
```

### Verify Service is Running
```bash
curl http://localhost:8082/actuator/health
```

## Testing with cURL

### Create Wallet
```bash
curl -X POST http://localhost:8082/api/v1/wallets \
  -H "Content-Type: application/json" \
  -d '{"userId": 123, "currency": "USD"}'
```

### Deposit Money
```bash
curl -X POST http://localhost:8082/api/v1/wallets/1/deposit \
  -H "Content-Type: application/json" \
  -d '{"amount": 1000.00, "description": "Initial deposit"}'
```

### Get Balance
```bash
curl http://localhost:8082/api/v1/wallets/1/balance
```

### Get Transaction History
```bash
curl http://localhost:8082/api/v1/wallets/1/transactions?page=0&size=10
```

## Integration with Payment Service

The Payment Service uses the Wallet Service to:

1. **Reserve sender funds** before processing payment
2. **Debit sender** when payment is approved
3. **Credit receiver** to complete payment
4. **Release reservation** when done (success or failure)

## Advantages of Ledger-Based Design

### vs. Stored Balance Approach

| Aspect | Ledger-Based ✅ | Stored Balance ❌ |
|--------|----------------|------------------|
| **Audit trail** | Complete history | No history |
| **Data integrity** | Tamper-proof | Can be modified |
| **Balance accuracy** | Always correct (calculated) | Can get out of sync |
| **Time-based queries** | Can calculate balance at any point | Not possible |
| **Regulatory compliance** | Meets banking standards | May not comply |

### Real-World Use Cases

- ✅ Banking systems
- ✅ Cryptocurrency wallets
- ✅ Payment processors (Stripe, PayPal)
- ✅ Accounting software
- ✅ Point-of-sale systems

## Performance Considerations

### Balance Calculation
```sql
-- Indexed query, very fast
SELECT SUM(amount) FROM ledger_entries WHERE wallet_id = ?
```

### Optimization
- Wallet ID is indexed
- SUM operation is efficient (O(n) where n = number of entries)
- For wallets with millions of entries, consider:
  - Periodic snapshots
  - Partitioning by date
  - Caching (with invalidation)

## Architecture

```
Controller Layer (REST API)
    ↓
Service Layer (Business Logic)
    ↓
Repository Layer (Data Access)
    ↓
Database (MySQL)
```

## Next Steps

1. Start infrastructure: `cd ../infrastructure && ./start.sh`
2. Start this service: `mvn spring-boot:run`
3. Create a wallet via API
4. Test deposits and balance queries
5. Integrate with Payment Service

## Monitoring

- **Health Check:** `http://localhost:8082/actuator/health`
- **Metrics:** `http://localhost:8082/actuator/metrics`
- **Info:** `http://localhost:8082/actuator/info`
