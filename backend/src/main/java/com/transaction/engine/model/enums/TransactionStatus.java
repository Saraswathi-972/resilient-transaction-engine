package com.transaction.engine.model.enums;

public enum TransactionStatus {

    RECEIVED,
    PROCESSING,
    PROCESSED,
    DUPLICATE,
    FAILED,
    RETRY_PENDING,
    PENDING_SEQUENCE
}