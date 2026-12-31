package com.transaction.engine.service;

import com.transaction.engine.exception.SequenceConflictException;
import com.transaction.engine.model.entity.Transaction;
import org.springframework.stereotype.Service;

import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentMap;

@Service
public class SequenceReservationService {

    private final ConcurrentMap<String, String> reservations =
            new ConcurrentHashMap<>();

    public void reserve(Transaction transaction) {

        String reservationKey = createKey(
                transaction.getAccountId(),
                transaction.getSequenceNumber()
        );

        String existingTransactionId = reservations.putIfAbsent(
                reservationKey,
                transaction.getTransactionId()
        );

        if (existingTransactionId != null) {

            throw new SequenceConflictException(
                    "Sequence " + transaction.getSequenceNumber()
                            + " is already reserved for account "
                            + transaction.getAccountId()
                            + " by transaction "
                            + existingTransactionId
            );
        }
    }

    private String createKey(String accountId, Long sequenceNumber) {
        return accountId + ":" + sequenceNumber;
    }

    public void release(Transaction transaction) {

        String reservationKey = createKey(
                transaction.getAccountId(),
                transaction.getSequenceNumber()
        );

        reservations.remove(
                reservationKey,
                transaction.getTransactionId()
        );
    }
}