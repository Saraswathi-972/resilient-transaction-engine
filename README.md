# Resilient Transaction Engine

A full-stack transaction processing application built using Java 17, Spring Boot 3.5.5, and Angular 18. It demonstrates idempotent transaction handling, duplicate detection, sequence-based ordering, retry management, concurrent processing, and JSON batch ingestion through a modern web dashboard.

## Key Features

### Backend
- **Asynchronous Processing:** Processes transactions in the background using Spring `@Async` and a configurable thread pool.
- **Idempotency:** Prevents duplicate transaction processing using transaction IDs.
- **Duplicate Detection:** Identifies repeated requests and rejects conflicting payloads.
- **Sequence-Based Ordering:** Ensures transactions for an account are processed in sequence order.
- **Retry Handling:** Retries transient processing failures with a configurable retry limit.
- **Batch Ingestion:** Reads and validates JSON transaction files with partial success handling.
- **Account Balance Management:** Maintains balances using thread-safe operations.
- **Request Validation:** Validates mandatory fields, amounts, currency codes, and sequence numbers.
- **Exception Handling:** Provides structured HTTP error responses.

### Frontend
- **Transaction Submission:** Submit CREDIT, DEBIT, and REVERSAL transactions.
- **Transaction Lookup:** Retrieve transaction details and processing status.
- **Account Balance:** View account balances.
- **Batch Processing:** Trigger JSON batch processing and view summary statistics and individual transaction results.
- **Dashboard UI:** Responsive navigation-based interface.

## Technology Stack

| Technology | Purpose |
|---|---|
| Java 17 | Programming language |
| Spring Boot 3.5.5 | Backend framework |
| Spring Web | REST APIs |
| Spring Validation | Request validation |
| Spring Async | Background processing |
| Maven | Build management |
| Jackson | JSON processing |
| JUnit 5 | Unit testing |
| Mockito | Mocking dependencies |
| Angular 18 | Frontend framework |
| TypeScript | Frontend development |
| HTML5 / CSS3 | UI development |
| RxJS | Asynchronous HTTP operations |
| Node.js / npm | Frontend tooling |

## Project Structure

```text
resilient-transaction-engine/
│
├── backend/
│   ├── src/
│   │   ├── main/
│   │   └── test/
│   ├── .mvn/
│   ├── mvnw
│   ├── mvnw.cmd
│   └── pom.xml
│
├── frontend/
│   ├── src/
│   │   ├── app/
│   │   │   ├── services/
│   │   │   ├── app.component.ts
│   │   │   ├── app.component.html
│   │   │   └── app.component.css
│   │   └── styles.css
│   ├── package.json
│   └── angular.json
│
├── docs/
│   └── api-testing.md
│
├── .gitignore
└── README.md
```

## Architecture

```text
                 Angular Dashboard
                        |
                        v
                 Spring Boot REST APIs
                        |
             +----------+----------+
             |                     |
             v                     v
      Transaction API         Batch API
             |                     |
             v                     v
      Transaction Service   Batch Processing
             |                Service
     +-------+--------+            |
     |       |        |            v
     v       v        v      Transaction Service
 Idempotency Sequence Retry         |
 Handling    Tracking Handling      |
     |       |        |             |
     +-------+--------+-------------+
                        |
                        v
              Async Transaction Processor
                        |
                        v
             Transaction Processing Service
                        |
                 +------+------+
                 |             |
                 v             v
            Balance Store  Pending Store
```

Current transaction state and account balances are maintained in memory.

## Prerequisites

- JDK 17
- Node.js 22+
- npm
- Git
- Postman (optional, for API testing)

## Run Locally

### 1. Clone the repository

```bash
git clone https://github.com/Saraswathi-972/resilient-transaction-engine.git

cd resilient-transaction-engine
```

### 2. Start the Spring Boot backend

Navigate to the backend directory:

```bash
cd backend
```

Build and run tests:

```powershell
.\mvnw.cmd clean test
```

Start the application:

```powershell
.\mvnw.cmd spring-boot:run
```

Backend URL:

`http://localhost:8080`

### 3. Start the Angular frontend

Open a separate terminal from the project root:

```bash
cd frontend
```

Install dependencies:

```bash
npm install
```

Start Angular:

```bash
npm start
```

Frontend URL:

`http://localhost:4200`

The Angular application communicates with the Spring Boot backend through REST APIs. The backend CORS configuration allows the local Angular development origin.

## API Endpoints

### Transaction APIs

Base path: `/api/v1/transactions`

| Method | Endpoint | Description |
|---|---|---|
| POST | `/` | Submit a transaction |
| GET | `/{transactionId}` | Retrieve transaction details |
| GET | `/accounts/{accountId}/balance` | Retrieve account balance |

### Batch API

| Method | Endpoint | Description |
|---|---|---|
| POST | `/api/v1/batch/process?fileName=transactions.json` | Process transactions from a JSON resource file |

Batch processing returns a summary containing total, processed, duplicate, pending, and failed counts, along with individual transaction results.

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

### Backend automated tests

From the `backend/` directory:

```powershell
.\mvnw.cmd clean test
```

### Frontend production build

From the `frontend/` directory:

```bash
npm run build
```

### API testing

API testing scenarios and verification details are documented in:

`docs/api-testing.md`

## Design Considerations and Limitations

- Transaction state and account balances are maintained in memory and are not persisted across application restarts.
- Concurrent data structures and per-account synchronization support safe concurrent processing.
- Batch processing supports partial success when individual records fail validation or processing.
- Batch processing currently executes synchronously and returns the completed processing summary.
- Permanent transaction failures require explicit recovery or sequence reconciliation before subsequent sequence numbers can proceed.
- The current implementation is intended as a technical assessment project rather than a production-ready banking system.

## Future Enhancements

- Persistent transaction storage using PostgreSQL.
- Durable asynchronous processing using Amazon SQS or Apache Kafka.
- Distributed idempotency and sequence coordination.
- Production-grade observability, metrics, and distributed tracing.
- Explicit failed-transaction recovery and sequence reconciliation.

## License

This project was developed as a technical assessment.
