
package com.transaction.engine.service;

import com.transaction.engine.exception.IdempotencyConflictException;
import com.transaction.engine.exception.TransactionNotFoundException;
import com.transaction.engine.mapper.TransactionMapper;
import com.transaction.engine.model.dto.TransactionRequest;
import com.transaction.engine.model.dto.TransactionResponse;
import com.transaction.engine.model.entity.Transaction;
import com.transaction.engine.model.enums.TransactionStatus;
import org.springframework.stereotype.Service;

import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentMap;

@Service
public class TransactionService {

    private final TransactionMapper transactionMapper;
    private final AsyncTransactionProcessor asyncProcessor;
    private final SequenceReservationService sequenceReservationService;

    private final ConcurrentMap<String, Transaction> transactions =
            new ConcurrentHashMap<>();

    public TransactionService(
            TransactionMapper transactionMapper,
            AsyncTransactionProcessor asyncProcessor,
            SequenceReservationService sequenceReservationService) {

        this.transactionMapper = transactionMapper;
        this.asyncProcessor = asyncProcessor;
        this.sequenceReservationService = sequenceReservationService;
    }

    public TransactionResponse submitTransaction(TransactionRequest request) {

        Transaction transaction = transactionMapper.toEntity(request);

        Transaction existing = transactions.putIfAbsent(
                transaction.getTransactionId(),
                transaction
        );

        if (existing != null) {

            if (!isSameRequest(existing, transaction)) {
                throw new IdempotencyConflictException(
                        "Transaction ID already exists with different payload: "
                                + transaction.getTransactionId()
                );
            }

            return new TransactionResponse(
                    existing.getTransactionId(),
                    existing.getAccountId(),
                    existing.getTransactionType(),
                    existing.getAmount(),
                    existing.getCurrency(),
                    existing.getSequenceNumber(),
                    TransactionStatus.DUPLICATE,
                    existing.getRetryCount()
            );
        }

        try {

            sequenceReservationService.reserve(transaction);

            // Submit to background executor.
            asyncProcessor.processAsync(transaction);

            // Return immediately without waiting for processing.
            return transactionMapper.toResponse(transaction);

        } catch (RuntimeException exception) {

            sequenceReservationService.release(transaction);

            transactions.remove(
                    transaction.getTransactionId(),
                    transaction
            );

            throw exception;
        }
    }

    private boolean isSameRequest(
            Transaction existing,
            Transaction incoming) {

        return existing.getAccountId().equals(incoming.getAccountId())
                && existing.getTransactionType() == incoming.getTransactionType()
                && existing.getAmount().compareTo(incoming.getAmount()) == 0
                && existing.getCurrency().equals(incoming.getCurrency())
                && existing.getSequenceNumber().equals(incoming.getSequenceNumber());
    }

    public TransactionResponse getTransaction(String transactionId) {

        Transaction transaction = transactions.get(transactionId);

        if (transaction == null) {
            throw new TransactionNotFoundException(
                    "Transaction not found: " + transactionId
            );
        }

        return transactionMapper.toResponse(transaction);
    }
}
