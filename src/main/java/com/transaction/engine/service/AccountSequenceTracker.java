package com.transaction.engine.service;

import org.springframework.stereotype.Component;

import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentMap;

@Component
public class AccountSequenceTracker {

    private final ConcurrentMap<String, Long> nextExpectedSequence =
            new ConcurrentHashMap<>();

    public long getExpectedSequence(String accountId) {
        return nextExpectedSequence.getOrDefault(accountId, 1L);
    }

    public void markProcessed(String accountId, long sequenceNumber) {
        nextExpectedSequence.put(accountId, sequenceNumber + 1);
    }
}