package com.transaction.engine.service;

import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentMap;

@Component
public class AccountBalanceStore {

    private final ConcurrentMap<String, BigDecimal> balances =
            new ConcurrentHashMap<>();

    public BigDecimal getBalance(String accountId) {
        return balances.getOrDefault(accountId, BigDecimal.ZERO);
    }

    public void updateBalance(String accountId, BigDecimal amount) {
        balances.merge(accountId, amount, BigDecimal::add);
    }
}