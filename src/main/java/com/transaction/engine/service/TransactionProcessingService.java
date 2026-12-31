package com.transaction.engine.service;

import com.transaction.engine.exception.PermanentProcessingException;
import com.transaction.engine.exception.TransientProcessingException;
import com.transaction.engine.model.entity.Transaction;
import com.transaction.engine.model.enums.TransactionStatus;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentMap;
import org.springframework.beans.factory.annotation.Value;

@Service
public class TransactionProcessingService {

    private final AccountSequenceTracker sequenceTracker;
    private final PendingTransactionStore pendingStore;
    private final TransientFailureSimulator failureSimulator;
    private final SequenceReservationService sequenceReservationService;


    @Value("${transaction.retry.max-retries:3}")
    private int maxRetries;

    private final AccountBalanceStore balanceStore;

    private final Set<String> appliedTransactionIds =
            ConcurrentHashMap.newKeySet();

    // One lock per account
    private final ConcurrentMap<String, Object> accountLocks =
            new ConcurrentHashMap<>();

    public TransactionProcessingService(
            AccountSequenceTracker sequenceTracker,
            PendingTransactionStore pendingStore,
            TransientFailureSimulator failureSimulator,
            AccountBalanceStore balanceStore,
            SequenceReservationService sequenceReservationService) {
        this.sequenceTracker = sequenceTracker;
        this.pendingStore = pendingStore;
        this.failureSimulator = failureSimulator;
        this.balanceStore = balanceStore;
        this.sequenceReservationService = sequenceReservationService;
    }

    public void process(Transaction transaction) {

        String accountId = transaction.getAccountId();

        Object accountLock = accountLocks.computeIfAbsent(
                accountId, key -> new Object()
        );

        synchronized (accountLock) {

            long expectedSequence =
                    sequenceTracker.getExpectedSequence(accountId);

            long incomingSequence = transaction.getSequenceNumber();

            if (incomingSequence > expectedSequence) {

                transaction.setStatus(TransactionStatus.PENDING_SEQUENCE);
                pendingStore.add(transaction);
                return;
            }

            if (incomingSequence < expectedSequence) {
                transaction.setStatus(TransactionStatus.DUPLICATE);
                sequenceReservationService.release(transaction);
                return;
            }

            processInOrder(transaction);

            drainPendingTransactions(accountId);
        }
    }



    private void processInOrder(Transaction transaction) {
        try {
            while (true) {
                transaction.setStatus(TransactionStatus.PROCESSING);

                try {
                    failureSimulator.simulateFailure(
                            transaction.getTransactionId()
                    );

                    applyBusinessEffect(transaction);

                    transaction.setStatus(TransactionStatus.PROCESSED);

                    sequenceTracker.markProcessed(
                            transaction.getAccountId(),
                            transaction.getSequenceNumber()
                    );

                    return;

                } catch (TransientProcessingException exception) {

                    transaction.incrementRetryCount();

                    if (transaction.getRetryCount() <= maxRetries) {
                        transaction.setStatus(TransactionStatus.RETRY_PENDING);
                        continue;
                    }

                    transaction.setStatus(TransactionStatus.FAILED);
                    return;

                } catch (PermanentProcessingException exception) {

                    transaction.setStatus(TransactionStatus.FAILED);
                    return;
                }
            }
        } finally {
            if (transaction.getStatus() == TransactionStatus.PROCESSED
                    || transaction.getStatus() == TransactionStatus.FAILED) {

                sequenceReservationService.release(transaction);
            }
        }
    }



    private void drainPendingTransactions(String accountId) {

        while (true) {

            long expectedSequence =
                    sequenceTracker.getExpectedSequence(accountId);

            Transaction nextTransaction =
                    pendingStore.getNext(accountId, expectedSequence);

            if (nextTransaction == null) {
                break;
            }

            pendingStore.remove(
                    accountId,
                    expectedSequence
            );

            processInOrder(nextTransaction);
        }
    }

    private void applyBusinessEffect(Transaction transaction) {

        String transactionId = transaction.getTransactionId();

        // Prevent the same transaction from changing balance twice
        if (appliedTransactionIds.contains(transactionId)) {
            return;
        }

        BigDecimal effectAmount = switch (transaction.getTransactionType()) {
            case CREDIT -> transaction.getAmount();
            case DEBIT -> transaction.getAmount().negate();
            case REVERSAL -> throw new PermanentProcessingException(
                    "Reversal requires a reference to the original transaction"
            );
        };

        balanceStore.updateBalance(
                transaction.getAccountId(),
                effectAmount
        );

        appliedTransactionIds.add(transactionId);
    }
}