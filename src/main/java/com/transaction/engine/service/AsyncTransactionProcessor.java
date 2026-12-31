
package com.transaction.engine.service;

import com.transaction.engine.model.entity.Transaction;
import com.transaction.engine.model.enums.TransactionStatus;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;

@Service
public class AsyncTransactionProcessor {

    private static final Logger log =
            LoggerFactory.getLogger(AsyncTransactionProcessor.class);

    private final TransactionProcessingService processingService;
    private final SequenceReservationService sequenceReservationService;

    public AsyncTransactionProcessor(
            TransactionProcessingService processingService,
            SequenceReservationService sequenceReservationService) {
        this.processingService = processingService;
        this.sequenceReservationService = sequenceReservationService;
    }

    @Async("transactionExecutor")
    public void processAsync(Transaction transaction) {

        log.info("Background processing started: {}",
                transaction.getTransactionId());

        try {
            processingService.process(transaction);

            log.info("Background processing completed: {} with status {}",
                    transaction.getTransactionId(),
                    transaction.getStatus());

        } catch (RuntimeException exception) {

            transaction.setStatus(TransactionStatus.FAILED);

            sequenceReservationService.release(transaction);

            log.error("Background processing failed: {}",
                    transaction.getTransactionId(), exception);
        }
    }
}
