
package com.transaction.engine.service;

import com.transaction.engine.exception.IdempotencyConflictException;
import com.transaction.engine.exception.TransactionNotFoundException;
import com.transaction.engine.mapper.TransactionMapper;
import com.transaction.engine.model.dto.TransactionRequest;
import com.transaction.engine.model.dto.TransactionResponse;
import com.transaction.engine.model.entity.Transaction;
import com.transaction.engine.model.enums.TransactionStatus;
import com.transaction.engine.model.enums.TransactionType;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.*;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class TransactionServiceTest {

    @Mock
    private TransactionMapper transactionMapper;

    @Mock
    private AsyncTransactionProcessor asyncProcessor;

    @Mock
    private SequenceReservationService sequenceReservationService;

    private TransactionService transactionService;

    @BeforeEach
    void setUp() {
        transactionService = new TransactionService(
                transactionMapper,
                asyncProcessor,
                sequenceReservationService
        );
    }

    private Transaction createTransaction(
            String transactionId,
            BigDecimal amount) {

        Transaction transaction = mock(Transaction.class);

        lenient().when(transaction.getTransactionId())
                .thenReturn(transactionId);

        lenient().when(transaction.getAccountId())
                .thenReturn("ACC-001");

        lenient().when(transaction.getTransactionType())
                .thenReturn(TransactionType.CREDIT);

        lenient().when(transaction.getAmount())
                .thenReturn(amount);

        lenient().when(transaction.getCurrency())
                .thenReturn("INR");

        lenient().when(transaction.getSequenceNumber())
                .thenReturn(1L);

        lenient().when(transaction.getRetryCount())
                .thenReturn(0);

        return transaction;
    }

    @Test
    void shouldAcceptFirstTransaction() {

        Transaction transaction =
                createTransaction("TXN-001", new BigDecimal("1000.00"));

        TransactionResponse expectedResponse =
                mock(TransactionResponse.class);

        when(transactionMapper.toEntity(isNull()))
                .thenReturn(transaction);

        when(transactionMapper.toResponse(transaction))
                .thenReturn(expectedResponse);

        TransactionResponse actualResponse =
                transactionService.submitTransaction(null);

        assertSame(expectedResponse, actualResponse);

        verify(sequenceReservationService).reserve(transaction);
        verify(asyncProcessor).processAsync(transaction);
    }

    @Test
    void shouldReturnDuplicateForSameTransactionIdAndPayload() {

        Transaction transaction =
                createTransaction("TXN-001", new BigDecimal("1000.00"));

        when(transactionMapper.toEntity(isNull()))
                .thenReturn(transaction);

        transactionService.submitTransaction(null);

        TransactionResponse duplicateResponse =
                transactionService.submitTransaction(null);

        assertEquals(
                TransactionStatus.DUPLICATE,
                duplicateResponse.status()
        );

        verify(sequenceReservationService, times(1))
                .reserve(transaction);

        verify(asyncProcessor, times(1))
                .processAsync(transaction);
    }

    @Test
    void shouldThrowExceptionForSameIdWithDifferentPayload() {

        Transaction first =
                createTransaction("TXN-001", new BigDecimal("1000.00"));

        Transaction second =
                createTransaction("TXN-001", new BigDecimal("2000.00"));

        when(transactionMapper.toEntity(isNull()))
                .thenReturn(first, second);

        transactionService.submitTransaction(null);

        assertThrows(
                IdempotencyConflictException.class,
                () -> transactionService.submitTransaction(null)
        );

        verify(sequenceReservationService).reserve(first);
        verify(asyncProcessor).processAsync(first);
        verifyNoMoreInteractions(asyncProcessor);
    }

    @Test
    void shouldRemoveTransactionWhenSequenceReservationFails() {

        Transaction transaction =
                createTransaction("TXN-001", new BigDecimal("1000.00"));

        when(transactionMapper.toEntity(isNull()))
                .thenReturn(transaction);

        doThrow(new RuntimeException("Sequence reservation failed"))
                .when(sequenceReservationService)
                .reserve(transaction);

        assertThrows(
                RuntimeException.class,
                () -> transactionService.submitTransaction(null)
        );

        assertThrows(
                TransactionNotFoundException.class,
                () -> transactionService.getTransaction("TXN-001")
        );

        verify(sequenceReservationService).reserve(transaction);
        verify(sequenceReservationService).release(transaction);

        verify(asyncProcessor, never()).processAsync(any());
    }


    @Test
    void shouldHandleConcurrentDuplicateSubmissions() throws Exception {

        int threadCount = 10;

        Transaction transaction =
                createTransaction(
                        "TXN-CONCURRENT-001",
                        new BigDecimal("1000.00")
                );

        TransactionResponse acceptedResponse =
                new TransactionResponse(
                        "TXN-CONCURRENT-001",
                        "ACC-001",
                        TransactionType.CREDIT,
                        new BigDecimal("1000.00"),
                        "INR",
                        1L,
                        TransactionStatus.RECEIVED,
                        0
                );

        when(transactionMapper.toEntity(isNull()))
                .thenReturn(transaction);

        when(transactionMapper.toResponse(transaction))
                .thenReturn(acceptedResponse);

        ExecutorService executor =
                Executors.newFixedThreadPool(threadCount);

        CountDownLatch startLatch = new CountDownLatch(1);

        List<Future<TransactionResponse>> futures =
                new ArrayList<>();

        try {

            // Submit all requests before releasing the threads.
            for (int i = 0; i < threadCount; i++) {

                Future<TransactionResponse> future =
                        executor.submit(() -> {

                            startLatch.await();

                            return transactionService.submitTransaction(null);
                        });

                futures.add(future);
            }

            // Release all threads simultaneously.
            startLatch.countDown();

            int acceptedCount = 0;
            int duplicateCount = 0;

            for (Future<TransactionResponse> future : futures) {

                TransactionResponse response =
                        future.get(5, TimeUnit.SECONDS);

                if (response.status() == TransactionStatus.DUPLICATE) {
                    duplicateCount++;
                } else if (response.status() == TransactionStatus.RECEIVED) {
                    acceptedCount++;
                }
            }

            assertEquals(1, acceptedCount);
            assertEquals(9, duplicateCount);

            verify(sequenceReservationService, times(1))
                    .reserve(transaction);

            verify(asyncProcessor, times(1))
                    .processAsync(transaction);

        } finally {

            executor.shutdownNow();
        }
    }

}
