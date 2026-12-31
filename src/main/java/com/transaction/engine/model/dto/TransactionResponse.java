
package com.transaction.engine.model.dto;

import com.transaction.engine.model.enums.TransactionStatus;
import com.transaction.engine.model.enums.TransactionType;

import java.math.BigDecimal;

public record TransactionResponse(
        String transactionId,
        String accountId,
        TransactionType transactionType,
        BigDecimal amount,
        String currency,
        Long sequenceNumber,
        TransactionStatus status,
        int retryCount
) {
}