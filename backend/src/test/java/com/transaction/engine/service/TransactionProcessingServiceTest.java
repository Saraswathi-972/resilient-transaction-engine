
package com.transaction.engine.service;

import com.transaction.engine.model.entity.Transaction;
import com.transaction.engine.model.enums.TransactionStatus;
import com.transaction.engine.model.enums.TransactionType;
import com.transaction.engine.exception.TransientProcessingException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

import java.math.BigDecimal;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class TransactionProcessingServiceTest {

    private AccountSequenceTracker sequenceTracker;
    private PendingTransactionStore pendingStore;
    private TransientFailureSimulator failureSimulator;
    private AccountBalanceStore balanceStore;
    private TransactionProcessingService processingService;
    private SequenceReservationService sequenceReservationService;

    @BeforeEach
    void setUp() {
        sequenceTracker = new AccountSequenceTracker();
        pendingStore = new PendingTransactionStore();
        failureSimulator = mock(TransientFailureSimulator.class);
        balanceStore = new AccountBalanceStore();

        sequenceReservationService = new SequenceReservationService();

        processingService = new TransactionProcessingService(
                sequenceTracker,
                pendingStore,
                failureSimulator,
                balanceStore,
                sequenceReservationService
        );

        ReflectionTestUtils.setField(processingService, "maxRetries", 3);
    }

    private Transaction createTransaction(
            String id,
            TransactionType type,
            String amount,
            long sequence) {

        return new Transaction(
                id,
                "ACC-001",
                type,
                new BigDecimal(amount),
                "INR",
                sequence,
                "REQ-" + id
        );
    }

    @Test
    void shouldProcessCreditAndUpdateBalance() {
        Transaction transaction = createTransaction(
                "TXN-CREDIT-001", TransactionType.CREDIT, "1000.00", 1
        );

        processingService.process(transaction);

        assertEquals(TransactionStatus.PROCESSED, transaction.getStatus());
        assertEquals(
                0,
                new BigDecimal("1000.00").compareTo(
                        balanceStore.getBalance("ACC-001"))
        );
        assertEquals(2, sequenceTracker.getExpectedSequence("ACC-001"));
    }

    @Test
    void shouldProcessDebitAndReduceBalance() {
        Transaction credit = createTransaction(
                "TXN-CREDIT-002", TransactionType.CREDIT, "1000.00", 1
        );

        Transaction debit = createTransaction(
                "TXN-DEBIT-001", TransactionType.DEBIT, "300.00", 2
        );

        processingService.process(credit);
        processingService.process(debit);

        assertEquals(TransactionStatus.PROCESSED, debit.getStatus());
        assertEquals(
                0,
                new BigDecimal("700.00").compareTo(
                        balanceStore.getBalance("ACC-001"))
        );
    }

    @Test
    void shouldRetryTransientFailureAndEventuallySucceed() {
        Transaction transaction = createTransaction(
                "TXN-RETRY-001", TransactionType.CREDIT, "500.00", 1
        );

        doThrow(new TransientProcessingException("Temporary failure"))
                .doNothing()
                .when(failureSimulator)
                .simulateFailure("TXN-RETRY-001");

        processingService.process(transaction);

        assertEquals(TransactionStatus.PROCESSED, transaction.getStatus());
        assertEquals(1, transaction.getRetryCount());
        assertEquals(
                0,
                new BigDecimal("500.00").compareTo(
                        balanceStore.getBalance("ACC-001"))
        );

        verify(failureSimulator, times(2))
                .simulateFailure("TXN-RETRY-001");
    }

    @Test
    void shouldFailPermanentReversalWithoutChangingBalance() {
        Transaction transaction = createTransaction(
                "TXN-REVERSAL-001", TransactionType.REVERSAL, "200.00", 1
        );

        processingService.process(transaction);

        assertEquals(TransactionStatus.FAILED, transaction.getStatus());
        assertEquals(
                0,
                BigDecimal.ZERO.compareTo(balanceStore.getBalance("ACC-001"))
        );
        assertEquals(0, transaction.getRetryCount());
    }

    @Test
    void shouldProcessPendingTransactionWhenEarlierSequenceArrives() {
        Transaction second = createTransaction(
                "TXN-SEQ-002", TransactionType.CREDIT, "200.00", 2
        );

        Transaction first = createTransaction(
                "TXN-SEQ-001", TransactionType.CREDIT, "100.00", 1
        );

        // Sequence 2 arrives first.
        processingService.process(second);

        assertEquals(TransactionStatus.PENDING_SEQUENCE, second.getStatus());
        assertEquals(
                0,
                BigDecimal.ZERO.compareTo(balanceStore.getBalance("ACC-001"))
        );

        // Sequence 1 arrives. Sequence 2 should be drained automatically.
        processingService.process(first);

        assertEquals(TransactionStatus.PROCESSED, first.getStatus());
        assertEquals(TransactionStatus.PROCESSED, second.getStatus());

        assertEquals(
                0,
                new BigDecimal("300.00").compareTo(
                        balanceStore.getBalance("ACC-001"))
        );

        assertEquals(3, sequenceTracker.getExpectedSequence("ACC-001"));
    }

    @Test
    void shouldReleaseSequenceReservationAfterSuccessfulProcessing() {
        Transaction transaction = createTransaction(
                "TXN-RELEASE-001", TransactionType.CREDIT, "500.00", 1
        );

        sequenceReservationService.reserve(transaction);

        processingService.process(transaction);

        assertEquals(TransactionStatus.PROCESSED, transaction.getStatus());

        // A new transaction should now be able to reserve the same sequence.
        Transaction nextTransaction = createTransaction(
                "TXN-RELEASE-002", TransactionType.CREDIT, "200.00", 1
        );

        assertDoesNotThrow(
                () -> sequenceReservationService.reserve(nextTransaction)
        );
    }

    @Test
    void shouldRetainReservationWhileTransactionIsPending() {
        Transaction second = createTransaction(
                "TXN-PENDING-002", TransactionType.CREDIT, "200.00", 2
        );

        sequenceReservationService.reserve(second);

        processingService.process(second);

        assertEquals(TransactionStatus.PENDING_SEQUENCE, second.getStatus());

        Transaction conflicting = createTransaction(
                "TXN-CONFLICT-002", TransactionType.CREDIT, "300.00", 2
        );

        assertThrows(
                com.transaction.engine.exception.SequenceConflictException.class,
                () -> sequenceReservationService.reserve(conflicting)
        );
    }
    @Test
    void shouldReleaseReservationAfterPendingTransactionIsProcessed() {

        Transaction second = createTransaction(
                "TXN-PENDING-RELEASE-002",
                TransactionType.CREDIT,
                "200.00",
                2
        );

        Transaction first = createTransaction(
                "TXN-PENDING-RELEASE-001",
                TransactionType.CREDIT,
                "100.00",
                1
        );

        sequenceReservationService.reserve(second);
        sequenceReservationService.reserve(first);

        // Sequence 2 waits for sequence 1.
        processingService.process(second);

        assertEquals(TransactionStatus.PENDING_SEQUENCE, second.getStatus());

        // Sequence 1 arrives and triggers automatic processing of sequence 2.
        processingService.process(first);

        assertEquals(TransactionStatus.PROCESSED, second.getStatus());

        // The same sequence should now be available for reservation.
        Transaction replacement = createTransaction(
                "TXN-REPLACEMENT-002",
                TransactionType.CREDIT,
                "300.00",
                2
        );

        assertDoesNotThrow(
                () -> sequenceReservationService.reserve(replacement)
        );
    }

    @Test
    void shouldFailAfterExceedingMaximumRetries() {
        Transaction transaction = createTransaction(
                "TXN-RETRY-EXHAUST-001",
                TransactionType.CREDIT,
                "500.00",
                1
        );

        doThrow(new TransientProcessingException("Temporary failure"))
                .when(failureSimulator)
                .simulateFailure("TXN-RETRY-EXHAUST-001");

        processingService.process(transaction);

        assertEquals(TransactionStatus.FAILED, transaction.getStatus());
        assertEquals(4, transaction.getRetryCount());

        assertEquals(
                0,
                BigDecimal.ZERO.compareTo(balanceStore.getBalance("ACC-001"))
        );

        verify(failureSimulator, times(4))
                .simulateFailure("TXN-RETRY-EXHAUST-001");
    }
}
