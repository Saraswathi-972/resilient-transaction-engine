
# API Testing Documentation

## Project: Resilient Transaction Engine

**Base URL:** `http://localhost:8080`

**API Base Path:** `/api/v1/transactions`

**Testing Tool:** Postman

---

## 1. Successful Transaction Submission

- **Method:** POST
- **Endpoint:** `/api/v1/transactions`
- **Expected Status:** 202 Accepted

**Request:**

```json
{
  "transactionId": "TXN-API-001",
  "accountId": "ACC-API-001",
  "transactionType": "CREDIT",
  "amount": 1000,
  "currency": "INR",
  "sequenceNumber": 1,
  "requestId": "REQ-API-001"
}
```

**Verification:** Transaction accepted for asynchronous processing.

---

## 2. Transaction Status Retrieval

- **Method:** GET
- **Endpoint:** `/api/v1/transactions/TXN-API-001`
- **Expected Status:** 200 OK

**Verification:** Transaction status transitions from RECEIVED to PROCESSED.

---

## 3. Account Balance Retrieval

- **Method:** GET
- **Endpoint:** `/api/v1/transactions/accounts/ACC-API-001/balance`
- **Expected Status:** 200 OK

**Expected Balance:** 1000.00 INR

**Verification:** Account balance reflects the successfully processed credit transaction.

---

## 4. Duplicate Transaction Submission

- **Method:** POST
- **Endpoint:** `/api/v1/transactions`
- **Expected Status:** 202 Accepted

**Verification:** Submitting the same transaction ID with the same payload is identified as DUPLICATE. The balance is not updated again.

---

## 5. Idempotency Conflict

- **Method:** POST
- **Endpoint:** `/api/v1/transactions`
- **Expected Status:** 409 Conflict

**Scenario:** Submit an existing transaction ID with a different amount.

**Verification:** Request is rejected with an idempotency conflict message. Existing transaction data and account balance remain unchanged.

---

## 6. Unknown Transaction Retrieval

- **Method:** GET
- **Endpoint:** `/api/v1/transactions/UNKNOWN-TXN-999`
- **Expected Status:** 404 Not Found

**Verification:** API returns a meaningful transaction-not-found error response.

---

## 7. Invalid Transaction Amount

- **Method:** POST
- **Endpoint:** `/api/v1/transactions`
- **Expected Status:** 400 Bad Request

**Scenario:** Submit a transaction with amount `0`.

**Verification:** Bean Validation rejects the invalid amount.

---

## 8. Invalid Currency

- **Method:** POST
- **Endpoint:** `/api/v1/transactions`
- **Expected Status:** 400 Bad Request

**Scenario:** Submit a transaction with currency `INDIA` instead of a three-letter currency code.

**Verification:** Bean Validation rejects the invalid currency.

---

## 9. Sequence-Based Transaction Processing

**Scenario:**
1. Submit sequence number 2 before sequence number 1.
2. Verify that sequence number 2 enters PENDING_SEQUENCE.
3. Submit sequence number 1.
4. Verify that sequence number 1 is processed.
5. Verify that sequence number 2 is automatically processed afterward.

**Verification:** Transactions are processed in account sequence order.

---

## 10. Batch Transaction Processing

- **Method:** POST
- **Endpoint:** `/api/v1/batch/process?fileName=transactions.json`
- **Expected Status:** 200 OK

**Verification:**
- Three sample transactions are accepted.
- Initial response reports all three as pending asynchronous processing.
- Subsequent status checks confirm all three transactions reach PROCESSED.

---

## 11. Automated Unit Tests

**Command:**

```bash
mvn clean test
```

**Result:** BUILD SUCCESS

Automated tests cover transaction processing, idempotency, duplicate detection, sequence ordering, retry handling, failure handling, and batch processing.

---

## Summary

The backend API was verified using Postman, and the automated test suite completed successfully.

Verified capabilities include:

- Asynchronous transaction processing
- Idempotent transaction submission
- Duplicate detection and conflict handling
- Account balance management
- Sequence-based transaction ordering
- Batch transaction ingestion
- Request validation
- Exception handling
- Retry and failure handling
