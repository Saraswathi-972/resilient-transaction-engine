
# Resilient Transaction Engine

A Java 17 and Spring Boot-based transaction processing engine featuring idempotency, duplicate detection, sequence-based ordering, retry handling, and fault-tolerant background processing.

## Key Features

- **Asynchronous Processing:** Processes transactions in background using Spring's `@Async` and a configurable thread pool.
- **Idempotency:** Prevents duplicate transaction processing using transaction IDs.
- **Duplicate Detection:** Identifies repeated requests and rejects conflicting payloads.
- **Sequence-Based Ordering:** Ensures transactions for an account are processed in sequence order.
- **Retry Handling:** Retries transient processing failures with a configurable retry limit.
- **Batch Ingestion:** Reads and validates transactions from JSON files, supporting partial success.
- **Account Balance Management:** Maintains account balances using thread-safe operations.
- **Request Validation:** Validates mandatory fields, amounts, currency codes, and sequence numbers.
- **Exception Handling:** Returns appropriate HTTP error responses for invalid and missing transactions.

## Technology Stack

| Technology | Purpose |
|---|---|
| Java 17 | Programming language |
| Spring Boot 3.5.5 | Application framework |
| Spring Web | REST APIs |
| Spring Validation | Request validation |
| Spring Async | Background processing |
| Maven | Build and dependency management |
| Jackson | JSON processing |
| JUnit 5 | Unit testing |
| Mockito | Mocking dependencies |

## Architecture

```text
                 Client / Postman
                        |
                        v
               Transaction Controller
                        |
                        v
                Transaction Service
                        |
             +----------+----------+
             |          |          |
             v          v          v
        Idempotency  Sequence   Transaction
         Handling    Tracking    Repository*
             |          |          |
             +----------+----------+
                        |
                        v
              Async Transaction
                  Processor
                        |
                        v
             Transaction Processing
                    Service
                        |
               +--------+--------+
               |                 |
               v                 v
          Balance Store     Pending Store
```

*Current transaction state is maintained in memory rather than a persistent database.

## Prerequisites

- JDK 17
- Maven 3.9+
- Postman (for API testing)

## Run Locally

Clone the repository:

```bash
git clone https://github.com/Saraswathi-972/resilient-transaction-engine.git
```

Navigate to the project:

```bash
cd resilient-transaction-engine
```

Build the application:

```bash
mvn clean install
```

Run the application:

```bash
mvn spring-boot:run
```

Application URL:

```text
http://localhost:8080
```

## API Endpoints

Base path: `/api/v1/transactions`

| Method | Endpoint | Description |
|---|---|---|
| POST | `/` | Submit a transaction |
| GET | `/{transactionId}` | Retrieve transaction status |
| GET | `/accounts/{accountId}/balance` | Retrieve account balance |
| POST | `/api/v1/batch/process?fileName=transactions.json` | Process a JSON batch file |

## Sample Transaction Request

```json
{
  "transactionId": "TXN-001",
  "accountId": "ACC-001",
  "transactionType": "CREDIT",
  "amount": 1000,
  "currency": "INR",
  "sequenceNumber": 1,
  "requestId": "REQ-001"
}
```

## Transaction Types

- CREDIT
- DEBIT
- REVERSAL

## Transaction Statuses

- RECEIVED
- PROCESSING
- PROCESSED
- DUPLICATE
- FAILED
- RETRY_PENDING
- PENDING_SEQUENCE

## Testing

Run the automated test suite:

```bash
mvn clean test
```

API testing scenarios and verification details are documented here:

[API Testing Documentation](docs/api-testing.md)

## Design Considerations and Limitations

- In-memory transaction storage is used for this assessment implementation. Transaction state and balances are not persisted across application restarts.
- Concurrent data structures and per-account synchronization are used to support safe concurrent processing.
- Batch processing provides partial success rather than failing the entire batch when an individual record is invalid.
- Batch responses represent the initial asynchronous submission state; final transaction statuses should be checked separately.
- Permanent transaction failures require an explicit recovery or sequence-reconciliation strategy before subsequent sequence numbers can proceed.

## Future Enhancements

- Persistent transaction storage using PostgreSQL.
- Durable asynchronous processing using a message broker such as Amazon SQS or Apache Kafka.
- Distributed idempotency and sequence coordination.
- Production-grade observability, metrics, and distributed tracing.
- Explicit failed-transaction recovery and sequence reconciliation.

## License

This project was developed as a technical assessment.
