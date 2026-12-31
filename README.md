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

## Key Technical Highlights

### 1. Idempotent Transaction Submission
- Uses `ConcurrentHashMap.putIfAbsent()` to atomically reserve transaction IDs.
- Prevents duplicate transactions from being processed more than once.
- Detects conflicting requests when an existing transaction ID is submitted with a different payload.

### 2. Sequence-Based Transaction Ordering
- Tracks transaction sequence numbers independently for each account.
- Uses per-account synchronization to preserve processing order.
- Stores out-of-order transactions until the expected sequence becomes available.

### 3. Asynchronous and Concurrent Processing
- Uses Spring `@Async` with a configurable `ThreadPoolTaskExecutor`.
- Supports concurrent processing across accounts.
- Uses per-account synchronization to protect account-level transaction processing.

### 4. Retry and Failure Handling
- Implements bounded retry handling for transient processing failures.
- Tracks retry counts and transaction processing statuses.
- Handles permanent failures separately from retryable failures.

### 5. Batch Ingestion
- Reads JSON transaction files using Jackson.
- Validates individual records before submission.
- Supports partial success, allowing valid records to proceed even when other records fail validation.
- Returns a batch summary with individual transaction results.

### 6. Automated Testing
- Uses JUnit 5 and Mockito to test service-layer behavior.
- Contains 19 automated test cases across four test classes.
- Covers duplicate detection, concurrent submissions, sequence ordering, retry handling, balance updates, and batch validation.
- Latest execution: 19 tests passed, 0 failures, 0 errors, 0 skipped.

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

```mermaid
flowchart TB
    UI["Angular 18 Dashboard"]

    API["Spring Boot REST APIs"]

    UI --> API

    API --> TC["Transaction Controller"]
    API --> BC["Batch Processing Controller"]

    TC --> TS["Transaction Service"]
    BC --> BS["Batch Processing Service"]
    BS --> TS

    TS --> IDEM["Idempotency Handling"]
    TS --> SEQ["Sequence Tracking"]
    TS --> RETRY["Retry Handling"]

    IDEM --> ASYNC["Async Transaction Processor"]
    SEQ --> ASYNC
    RETRY --> ASYNC

    ASYNC --> TPS["Transaction Processing Service"]

    TPS --> BAL["Balance Store"]
    TPS --> PENDING["Pending Transaction Store"]

    classDef frontend fill:#dbeafe,stroke:#2563eb,color:#1e3a8a
    classDef backend fill:#dcfce7,stroke:#16a34a,color:#14532d
    classDef processing fill:#fef3c7,stroke:#d97706,color:#78350f
    classDef storage fill:#f3e8ff,stroke:#9333ea,color:#581c87

    class UI frontend
    class API,TC,BC,TS,BS backend
    class IDEM,SEQ,RETRY,ASYNC,TPS processing
    class BAL,PENDING storage
```

Current transaction state and account balances are maintained in memory.

## Application Screenshots

### Transaction Dashboard
![Transaction Dashboard](docs/transaction-dashboard.png)

### Submit Transaction
![Submit Transaction](docs/submit-transaction.png)

### Transaction Lookup
![Transaction Lookup](docs/transaction-lookup.png)

### Account Balance
![Account Balance](docs/account-balance.png)

### Batch Processing
![Batch Processing](docs/batch-processing.png)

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

### Backend Test Execution

The backend test suite contains 19 automated test cases across four test classes, covering:

- Transaction submission and idempotency
- Duplicate and concurrent request handling
- Sequence-based transaction processing
- Transient failure retry and retry exhaustion
- Credit, debit, and permanent failure scenarios
- Batch validation and partial success

Run from the project root:

```bash
cd backend
./mvnw clean test
```

Latest verified result:

- Tests run: 19
- Failures: 0
- Errors: 0
- Skipped: 0
- Build: SUCCESS

### Frontend Production Build

From the `frontend/` directory:

```bash
npm run build
```

### API Testing

API testing scenarios and verification details are documented in:

`docs/api-testing.md`

## Design Considerations and Limitations

- Transaction state and account balances are maintained in memory and are not persisted across application restarts.
- Concurrent data structures and per-account synchronization support safe concurrent processing.
- Batch processing supports partial success when individual records fail validation or processing.
- Batch submission executes synchronously and returns an initial processing summary, while individual transaction processing continues asynchronously.
- Permanent transaction failures require explicit recovery or sequence reconciliation before subsequent sequence numbers can proceed.
- The current implementation is intended as a technical assessment project rather than a production-ready banking system.

## Future Enhancements

- Persistent transaction storage using PostgreSQL.
- Durable asynchronous processing using Amazon SQS or Apache Kafka.
- Distributed idempotency and sequence coordination.
- Production-grade observability, metrics, and distributed tracing.
- Explicit failed-transaction recovery and sequence reconciliation.


## AI-Assisted Development

AI tools were used during development to assist with:

- Exploring implementation approaches and design alternatives.
- Reviewing code structure and identifying potential edge cases.
- Developing unit test scenarios and debugging issues.
- Improving project documentation and API examples.

AI-generated suggestions were reviewed and validated through code inspection, automated testing, application execution, and API testing.

Implementation decisions, testing, and final validation were performed as part of the development process.

## License

This project was developed as a technical assessment.
