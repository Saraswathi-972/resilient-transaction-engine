
package com.transaction.engine.mapper;

import com.transaction.engine.model.dto.TransactionRequest;
import com.transaction.engine.model.dto.TransactionResponse;
import com.transaction.engine.model.entity.Transaction;
import org.springframework.stereotype.Component;

@Component
public class TransactionMapper {

    public Transaction toEntity(TransactionRequest request) {

        return new Transaction(
                request.getTransactionId(),
                request.getAccountId(),
                request.getTransactionType(),
                request.getAmount(),
                request.getCurrency(),
                request.getSequenceNumber(),
                request.getRequestId()
        );
    }

    public TransactionResponse toResponse(Transaction transaction) {

        return new TransactionResponse(
                transaction.getTransactionId(),
                transaction.getAccountId(),
                transaction.getTransactionType(),
                transaction.getAmount(),
                transaction.getCurrency(),
                transaction.getSequenceNumber(),
                transaction.getStatus(),
                transaction.getRetryCount()
        );
    }
}