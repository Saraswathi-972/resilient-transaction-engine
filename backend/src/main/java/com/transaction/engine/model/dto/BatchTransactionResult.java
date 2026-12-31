
package com.transaction.engine.model.dto;

public record BatchTransactionResult(
        String transactionId,
        String status,
        String message
) {
}
