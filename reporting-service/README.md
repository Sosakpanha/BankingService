# Reporting Service

Analytics and reporting service providing business intelligence, transaction analytics, and wallet performance metrics.

## Features

- **Dashboard Overview**: Real-time business metrics
- **Transaction Analytics**: Volume, success rates, fee analysis
- **Wallet Snapshots**: Daily balance tracking and history
- **User Activity Reports**: Login patterns and transaction behavior
- **Time-Series Analysis**: Historical trends and patterns
- **Sample Data Generation**: Testing and development support

## Architecture

```
┌─────────────────────────────────────────────┐
│         Reporting Service (Port 8085)       │
├─────────────────────────────────────────────┤
│  Controller Layer                           │
│    └─ ReportingController                   │
│                                             │
│  Service Layer                              │
│    └─ ReportingServiceImpl                  │
│                                             │
│  Repository Layer                           │
│    ├─ TransactionReportRepository           │
│    ├─ WalletSnapshotRepository              │
│    └─ UserActivityReportRepository          │
│                                             │
│  Database (MySQL - Port 3310)               │
│    ├─ transaction_reports                   │
│    ├─ wallet_snapshots                      │
│    └─ user_activity_reports                 │
└─────────────────────────────────────────────┘
```

## Database Schema

### transaction_reports
Daily aggregated transaction statistics.

```sql
CREATE TABLE transaction_reports (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    report_date DATE NOT NULL UNIQUE,
    total_transactions BIGINT DEFAULT 0,
    total_volume DECIMAL(19,4) DEFAULT 0,
    successful_transactions BIGINT DEFAULT 0,
    failed_transactions BIGINT DEFAULT 0,
    total_fees DECIMAL(19,4) DEFAULT 0,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP
);
```

### wallet_snapshots
Daily snapshots of wallet balances and activity.

```sql
CREATE TABLE wallet_snapshots (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    wallet_id BIGINT NOT NULL,
    snapshot_date DATE NOT NULL,
    balance DECIMAL(19,4) NOT NULL,
    total_credits DECIMAL(19,4) DEFAULT 0,
    total_debits DECIMAL(19,4) DEFAULT 0,
    transaction_count BIGINT DEFAULT 0,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    UNIQUE KEY (wallet_id, snapshot_date)
);
```

### user_activity_reports
Daily user engagement and transaction metrics.

```sql
CREATE TABLE user_activity_reports (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    user_id BIGINT NOT NULL,
    report_date DATE NOT NULL,
    login_count INT DEFAULT 0,
    transaction_count INT DEFAULT 0,
    total_sent DECIMAL(19,4) DEFAULT 0,
    total_received DECIMAL(19,4) DEFAULT 0,
    last_activity_at TIMESTAMP,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    UNIQUE KEY (user_id, report_date)
);
```

## API Endpoints

### Dashboard Overview
Get comprehensive business metrics for a specific date.

```bash
GET /api/reports/dashboard?date=2024-01-15

Response:
{
  "date": "2024-01-15",
  "transactionStats": {
    "totalTransactions": 1234,
    "totalVolume": 567890.50,
    "successfulTransactions": 1200,
    "failedTransactions": 34,
    "successRate": 97.25
  },
  "walletStats": {
    "totalWallets": 500,
    "totalBalance": 1250000.00,
    "averageBalance": 2500.00
  },
  "userStats": {
    "totalActiveUsers": 450,
    "totalTransactingUsers": 380,
    "averageTransactionsPerUser": 3
  }
}
```

### Transaction Report (Single Date)
Get detailed transaction analytics for a specific date.

```bash
GET /api/reports/transactions/2024-01-15

Response:
{
  "reportDate": "2024-01-15",
  "totalTransactions": 1234,
  "totalVolume": 567890.50,
  "successfulTransactions": 1200,
  "failedTransactions": 34,
  "totalFees": 1234.56,
  "successRate": 97.25,
  "averageTransactionSize": 460.35
}
```

### Transaction Reports (Date Range)
Get transaction analytics for a date range.

```bash
GET /api/reports/transactions?startDate=2024-01-01&endDate=2024-01-31

Response: [
  {
    "reportDate": "2024-01-31",
    "totalTransactions": 1500,
    ...
  },
  {
    "reportDate": "2024-01-30",
    "totalTransactions": 1400,
    ...
  }
]
```

### Wallet Snapshot
Get wallet balance snapshot for a specific date.

```bash
GET /api/reports/wallets/1/snapshot?date=2024-01-15

Response:
{
  "walletId": 1,
  "snapshotDate": "2024-01-15",
  "balance": 5000.00,
  "totalCredits": 3000.00,
  "totalDebits": 2000.00,
  "transactionCount": 25,
  "netChange": 1000.00
}
```

### Wallet History
Get wallet balance history over a date range.

```bash
GET /api/reports/wallets/1/history?startDate=2024-01-01&endDate=2024-01-31

Response: [
  {
    "walletId": 1,
    "snapshotDate": "2024-01-31",
    "balance": 5500.00,
    "netChange": 500.00,
    ...
  },
  {
    "walletId": 1,
    "snapshotDate": "2024-01-30",
    "balance": 5000.00,
    "netChange": -200.00,
    ...
  }
]
```

### Generate Sample Data
Generate 30 days of sample data for testing.

```bash
POST /api/reports/generate-sample-data

Response: "Sample data generated successfully for last 30 days"
```

## Use Cases

### 1. Business Dashboard
Monitor key business metrics:
- Daily transaction volume and count
- Success/failure rates
- Revenue from fees
- Active user count

### 2. Wallet Performance
Track wallet activity:
- Balance trends over time
- Credit/debit patterns
- Transaction frequency
- Top wallets by balance

### 3. User Behavior Analysis
Understand user engagement:
- Login frequency
- Transaction patterns
- Sending/receiving volume
- Activity trends

### 4. Trend Analysis
Identify patterns:
- Peak transaction times
- Seasonal variations
- Growth metrics
- Anomaly detection

## Data Aggregation Strategy

### Current Implementation (Sample Data)
- Uses `generateSampleData()` for testing
- Creates synthetic reports for development
- Useful for frontend integration without backend dependencies

### Production Implementation
In production, implement scheduled aggregation jobs:

```java
@Scheduled(cron = "0 0 1 * * *") // Run at 1 AM daily
public void aggregateDailyReports() {
    LocalDate yesterday = LocalDate.now().minusDays(1);

    // 1. Query Payment Service database (read replica)
    List<Payment> payments = paymentRepository.findByDate(yesterday);

    // 2. Aggregate transaction statistics
    TransactionReport report = aggregateTransactions(payments);

    // 3. Query Wallet Service database (read replica)
    List<Wallet> wallets = walletRepository.findAll();

    // 4. Create wallet snapshots
    wallets.forEach(wallet -> createSnapshot(wallet, yesterday));

    // 5. Query Auth Service for user activity
    List<AuditLog> logs = auditLogRepository.findByDate(yesterday);

    // 6. Aggregate user activity
    aggregateUserActivity(logs, yesterday);
}
```

### Alternative: Event Sourcing
Use RabbitMQ events for real-time aggregation:

```java
@RabbitListener(queues = "payment.completed")
public void onPaymentCompleted(PaymentEvent event) {
    updateTransactionReport(event);
    updateWalletSnapshot(event);
    updateUserActivity(event);
}
```

## Scaling Considerations

### Read Replicas
- Connect to read replicas of other services' databases
- Avoid impacting production transaction performance
- Enable complex analytical queries

### Caching Strategy
```java
@Cacheable(value = "dashboard", key = "#date")
public DashboardResponse getDashboard(LocalDate date) {
    // Cache dashboard data for 1 hour
}
```

### Database Optimization
- Partitioning by date (monthly or yearly)
- Indexes on frequently queried columns
- Materialized views for complex aggregations
- Archive old data to cold storage

### Data Warehouse
For advanced analytics:
- Export to data warehouse (Snowflake, BigQuery)
- Use ETL pipelines (Apache Airflow)
- Enable complex OLAP queries
- Machine learning for predictions

## Local Development

### Prerequisites
- Docker and Docker Compose running
- MySQL on port 3310
- Other services optional (for full integration)

### Run Service
```bash
cd reporting-service
mvn spring-boot:run
```

### Generate Test Data
```bash
curl -X POST http://localhost:8085/api/reports/generate-sample-data
```

### Query Dashboard
```bash
curl http://localhost:8085/api/reports/dashboard
```

### Query Transaction Reports (Last 7 Days)
```bash
START_DATE=$(date -v-7d +%Y-%m-%d)
END_DATE=$(date +%Y-%m-%d)
curl "http://localhost:8085/api/reports/transactions?startDate=$START_DATE&endDate=$END_DATE"
```

## Testing

### Unit Tests
Test business logic in service layer:
```java
@Test
void testCalculateSuccessRate() {
    BigDecimal rate = reportingService.calculateSuccessRate(950L, 1000L);
    assertEquals(95.0, rate.doubleValue());
}
```

### Integration Tests
Test with actual database:
```java
@SpringBootTest
@Transactional
class ReportingServiceIntegrationTest {
    @Test
    void testDashboardGeneration() {
        // Generate sample data
        reportingService.generateSampleData();

        // Query dashboard
        DashboardResponse dashboard = reportingService.getDashboard(LocalDate.now());

        // Assertions
        assertNotNull(dashboard);
        assertTrue(dashboard.getTransactionStats().getTotalTransactions() > 0);
    }
}
```

## Monitoring

### Key Metrics
- Report generation latency
- Query response times
- Cache hit rates
- Database query performance

### Alerts
- Report generation failures
- Query timeouts
- Database connection issues
- Stale data warnings

## Future Enhancements

### Real-Time Analytics
- WebSocket for live dashboard updates
- Streaming aggregation with Apache Flink
- Real-time anomaly detection

### Advanced Reporting
- Custom report builder
- Scheduled email reports
- Export to CSV/Excel/PDF
- Interactive data visualization

### Machine Learning
- Fraud detection
- Transaction pattern analysis
- User churn prediction
- Revenue forecasting

### Multi-Tenant Support
- Organization-level reporting
- Role-based access control
- Custom metrics per tenant
- White-label dashboards

## Configuration

### application.yml
```yaml
spring:
  application:
    name: reporting-service
  datasource:
    url: jdbc:mysql://localhost:3310/reporting_db
    username: root
    password: rootpassword
  jpa:
    hibernate:
      ddl-auto: validate
    show-sql: true

server:
  port: 8085

# Caching (add Redis for production)
spring:
  cache:
    type: simple  # Use Redis in production
    cache-names: dashboard,transactions,wallets
```

## Production Checklist

- [ ] Set up read replicas for source databases
- [ ] Implement scheduled aggregation jobs
- [ ] Add Redis caching layer
- [ ] Configure database partitioning
- [ ] Set up monitoring and alerts
- [ ] Implement rate limiting on API endpoints
- [ ] Add authentication/authorization
- [ ] Enable database connection pooling
- [ ] Configure backup and retention policies
- [ ] Set up log aggregation
- [ ] Document data privacy compliance
- [ ] Load testing for query performance

## License

Banking Service - Reporting Service
