
package com.transaction.engine.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.transaction.engine.model.dto.BatchProcessingSummary;
import com.transaction.engine.model.dto.TransactionResponse;
import com.transaction.engine.model.enums.TransactionStatus;
import com.transaction.engine.model.enums.TransactionType;
import jakarta.validation.Validation;
import jakarta.validation.Validator;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.io.ByteArrayInputStream;
import java.nio.charset.StandardCharsets;
import java.math.BigDecimal;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

class BatchProcessingServiceTest {

    private TransactionService transactionService;
    private BatchProcessingService batchProcessingService;
    private Validator validator;

    @BeforeEach
    void setUp() {
        transactionService = mock(TransactionService.class);

        validator = Validation.buildDefaultValidatorFactory()
                .getValidator();

        batchProcessingService = new BatchProcessingService(
                new ObjectMapper(),
                validator,
                transactionService
        );
    }

    @Test
    void shouldProcessAllValidTransactions() throws Exception {

        String json = """
                [
                  {
                    "transactionId": "TXN-101",
                    "accountId": "ACC-101",
                    "transactionType": "CREDIT",
                    "amount": 1000,
                    "currency": "INR",
                    "sequenceNumber": 1,
                    "requestId": "REQ-101"
                  },
                  {
                    "transactionId": "TXN-102",
                    "accountId": "ACC-101",
                    "transactionType": "DEBIT",
                    "amount": 200,
                    "currency": "INR",
                    "sequenceNumber": 2,
                    "requestId": "REQ-102"
                  }
                ]
                """;

        when(transactionService.submitTransaction(any()))
                .thenReturn(response(TransactionStatus.PROCESSED));

        var summary = process(json);

        assertEquals(2, summary.totalTransactions());
        assertEquals(2, summary.processed());
        assertEquals(0, summary.failed());

        verify(transactionService, times(2))
                .submitTransaction(any());
    }

    @Test
    void shouldRejectInvalidTransactionAndContinueBatch()
            throws Exception {

        String json = """
                [
                  {
                    "transactionId": "TXN-INVALID",
                    "accountId": "ACC-101",
                    "transactionType": "CREDIT",
                    "amount": -100,
                    "currency": "INR",
                    "sequenceNumber": 1,
                    "requestId": "REQ-INVALID"
                  },
                  {
                    "transactionId": "TXN-VALID",
                    "accountId": "ACC-101",
                    "transactionType": "CREDIT",
                    "amount": 500,
                    "currency": "INR",
                    "sequenceNumber": 1,
                    "requestId": "REQ-VALID"
                  }
                ]
                """;

        when(transactionService.submitTransaction(any()))
                .thenReturn(response(TransactionStatus.PROCESSED));

        var summary = process(json);

        assertEquals(2, summary.totalTransactions());
        assertEquals(1, summary.processed());
        assertEquals(1, summary.failed());

        verify(transactionService, times(1))
                .submitTransaction(any());
    }

    @Test
    void shouldCountDuplicateTransactions() throws Exception {

        String json = """
                [
                  {
                    "transactionId": "TXN-DUP",
                    "accountId": "ACC-101",
                    "transactionType": "CREDIT",
                    "amount": 100,
                    "currency": "INR",
                    "sequenceNumber": 1,
                    "requestId": "REQ-101"
                  },
                  {
                    "transactionId": "TXN-DUP",
                    "accountId": "ACC-101",
                    "transactionType": "CREDIT",
                    "amount": 100,
                    "currency": "INR",
                    "sequenceNumber": 1,
                    "requestId": "REQ-102"
                  }
                ]
                """;

        when(transactionService.submitTransaction(any()))
                .thenReturn(response(TransactionStatus.PROCESSED))
                .thenReturn(response(TransactionStatus.DUPLICATE));

        var summary = process(json);

        assertEquals(2, summary.totalTransactions());
        assertEquals(1, summary.processed());
        assertEquals(1, summary.duplicates());
        assertEquals(0, summary.failed());
    }

    @Test
    void shouldContinueWhenOneTransactionThrowsException()
            throws Exception {

        String json = """
                [
                  {
                    "transactionId": "TXN-FAIL",
                    "accountId": "ACC-101",
                    "transactionType": "CREDIT",
                    "amount": 100,
                    "currency": "INR",
                    "sequenceNumber": 1,
                    "requestId": "REQ-FAIL"
                  },
                  {
                    "transactionId": "TXN-SUCCESS",
                    "accountId": "ACC-102",
                    "transactionType": "CREDIT",
                    "amount": 200,
                    "currency": "INR",
                    "sequenceNumber": 1,
                    "requestId": "REQ-SUCCESS"
                  }
                ]
                """;

        when(transactionService.submitTransaction(any()))
                .thenThrow(new RuntimeException("Simulated failure"))
                .thenReturn(response(TransactionStatus.PROCESSED));

        var summary = process(json);

        assertEquals(2, summary.totalTransactions());
        assertEquals(1, summary.processed());
        assertEquals(1, summary.failed());

        verify(transactionService, times(2))
                .submitTransaction(any());
    }

    private BatchProcessingSummary process(String json)
            throws Exception {

        return batchProcessingService.processBatch(
                new ByteArrayInputStream(
                        json.getBytes(StandardCharsets.UTF_8)
                )
        );
    }

    private TransactionResponse response(TransactionStatus status) {
        return new TransactionResponse(
                "TXN-TEST",
                "ACC-TEST",
                TransactionType.CREDIT,
                BigDecimal.valueOf(100),
                "INR",
                1L,
                status,
                0
        );
    }
}
