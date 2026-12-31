package com.transaction.engine.service;

import com.transaction.engine.exception.PermanentProcessingException;
import com.transaction.engine.exception.TransientProcessingException;
import org.springframework.stereotype.Component;

import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

@Component
public class TransientFailureSimulator {

    private final Set<String> failedOnce =
            ConcurrentHashMap.newKeySet();

    public void simulateFailure(String transactionId) {

        if (transactionId.contains("RETRY")
                && failedOnce.add(transactionId)) {

            throw new TransientProcessingException(
                    "Simulated temporary processing failure"
            );
        }
        if (transactionId.contains("PERMANENT")) {
            throw new PermanentProcessingException(
                    "Simulated permanent processing failure"
            );
        }
    }
}