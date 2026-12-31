
package com.transaction.engine.model.entity;

import com.transaction.engine.model.enums.TransactionStatus;
import com.transaction.engine.model.enums.TransactionType;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public class Transaction {
    @NotBlank
    private String transactionId;

    @NotBlank
    private String accountId;
    private TransactionType transactionType;

    @NotNull
    @DecimalMin("0.01")
    private BigDecimal amount;
    private String currency;

    @NotNull
    @Positive
    private Long sequenceNumber;
    private String requestId;

    private TransactionStatus status;
    private int retryCount;

    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;

    public Transaction() {
    }

    public Transaction(
            String transactionId,
            String accountId,
            TransactionType transactionType,
            BigDecimal amount,
            String currency,
            Long sequenceNumber,
            String requestId) {

        this.transactionId = transactionId;
        this.accountId = accountId;
        this.transactionType = transactionType;
        this.amount = amount;
        this.currency = currency;
        this.sequenceNumber = sequenceNumber;
        this.requestId = requestId;

        this.status = TransactionStatus.RECEIVED;
        this.retryCount = 0;
        this.createdAt = LocalDateTime.now();
        this.updatedAt = LocalDateTime.now();
    }

    public String getTransactionId() {
        return transactionId;
    }

    public String getAccountId() {
        return accountId;
    }

    public TransactionType getTransactionType() {
        return transactionType;
    }

    public BigDecimal getAmount() {
        return amount;
    }

    public String getCurrency() {
        return currency;
    }

    public Long getSequenceNumber() {
        return sequenceNumber;
    }

    public String getRequestId() {
        return requestId;
    }

    public TransactionStatus getStatus() {
        return status;
    }

    public int getRetryCount() {
        return retryCount;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public LocalDateTime getUpdatedAt() {
        return updatedAt;
    }

    public void setStatus(TransactionStatus status) {
        this.status = status;
        this.updatedAt = LocalDateTime.now();
    }

    public void incrementRetryCount() {
        this.retryCount++;
        this.updatedAt = LocalDateTime.now();
    }
}