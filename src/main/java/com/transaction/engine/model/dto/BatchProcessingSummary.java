
package com.transaction.engine.model.dto;

import java.util.List;

public record BatchProcessingSummary(
        int totalTransactions,
        int processed,
        int duplicates,
        int pending,
        int failed,
        List<BatchTransactionResult> results
) {
}
