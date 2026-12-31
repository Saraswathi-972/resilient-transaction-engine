
package com.transaction.engine.controller;

import com.transaction.engine.model.dto.TransactionRequest;
import com.transaction.engine.model.dto.TransactionResponse;
import com.transaction.engine.service.AccountBalanceStore;
import com.transaction.engine.service.TransactionService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;

@RestController
@RequestMapping("/api/v1/transactions")
public class TransactionController {

    private final TransactionService transactionService;
    private final AccountBalanceStore balanceStore;

    public TransactionController(TransactionService transactionService, AccountBalanceStore balanceStore) {
        this.transactionService = transactionService;
        this.balanceStore = balanceStore;
    }

    @PostMapping
    public ResponseEntity<TransactionResponse> submitTransaction(
            @Valid @RequestBody TransactionRequest request) {

        TransactionResponse response =
                transactionService.submitTransaction(request);

        return ResponseEntity
                .status(HttpStatus.ACCEPTED)
                .body(response);
    }

    @GetMapping("/accounts/{accountId}/balance")
    public ResponseEntity<BigDecimal> getAccountBalance(
            @PathVariable String accountId) {

        BigDecimal balance = balanceStore.getBalance(accountId);

        return ResponseEntity.ok(balance);
    }

    @GetMapping("/{transactionId}")
    public ResponseEntity<TransactionResponse> getTransaction(
            @PathVariable String transactionId) {

        return ResponseEntity.ok(
                transactionService.getTransaction(transactionId)
        );
    }
}