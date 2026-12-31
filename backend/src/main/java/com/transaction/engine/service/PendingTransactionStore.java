package com.transaction.engine.service;

import com.transaction.engine.model.entity.Transaction;
import org.springframework.stereotype.Component;

import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentMap;
import java.util.concurrent.ConcurrentSkipListMap;

@Component
public class PendingTransactionStore {

    private final ConcurrentMap<String, ConcurrentSkipListMap<Long, Transaction>>
            pendingTransactions = new ConcurrentHashMap<>();

    public void add(Transaction transaction) {

        pendingTransactions
                .computeIfAbsent(
                        transaction.getAccountId(),
                        accountId -> new ConcurrentSkipListMap<>()
                )
                .put(transaction.getSequenceNumber(), transaction);
    }

    public Transaction getNext(String accountId, long expectedSequence) {

        ConcurrentSkipListMap<Long, Transaction> accountTransactions =
                pendingTransactions.get(accountId);

        if (accountTransactions == null) {
            return null;
        }

        return accountTransactions.get(expectedSequence);
    }

    public void remove(String accountId, long sequenceNumber) {

        ConcurrentSkipListMap<Long, Transaction> accountTransactions =
                pendingTransactions.get(accountId);

        if (accountTransactions != null) {
            accountTransactions.remove(sequenceNumber);
        }
    }
}