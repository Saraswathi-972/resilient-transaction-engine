
package com.transaction.engine.service;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.transaction.engine.model.dto.*;
import com.transaction.engine.model.enums.TransactionStatus;
import jakarta.validation.Validator;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.core.io.ClassPathResource;
import org.springframework.stereotype.Service;

import java.io.InputStream;
import java.util.ArrayList;
import java.util.List;

@Service
public class BatchProcessingService {

    private static final Logger log =
            LoggerFactory.getLogger(BatchProcessingService.class);

    private final ObjectMapper objectMapper;
    private final Validator validator;
    private final TransactionService transactionService;

    public BatchProcessingService(
            ObjectMapper objectMapper,
            Validator validator,
            TransactionService transactionService) {
        this.objectMapper = objectMapper;
        this.validator = validator;
        this.transactionService = transactionService;
    }

    public BatchProcessingSummary processBatch(String fileName)
            throws Exception {

        try (InputStream inputStream =
                     new ClassPathResource(fileName).getInputStream()) {
            return processBatch(inputStream);
        }
    }

    public BatchProcessingSummary processBatch(InputStream inputStream)
            throws Exception {

        List<TransactionRequest> requests = objectMapper.readValue(
                inputStream,
                new TypeReference<List<TransactionRequest>>() {}
        );

        log.info("Batch processing started. Total transactions: {}",
                requests.size());

        int processed = 0;
        int duplicates = 0;
        int pending = 0;
        int failed = 0;

        List<BatchTransactionResult> results = new ArrayList<>();

        for (TransactionRequest request : requests) {

            String transactionId = request.getTransactionId();

            try {
                var violations = validator.validate(request);

                if (!violations.isEmpty()) {
                    String message = violations.stream()
                            .map(v -> v.getPropertyPath() + ": " + v.getMessage())
                            .reduce((a, b) -> a + "; " + b)
                            .orElse("Validation failed");

                    failed++;

                    log.warn("Batch validation failed for transaction {}: {}",
                            transactionId, message);

                    results.add(new BatchTransactionResult(
                            transactionId, "FAILED", message
                    ));
                    continue;
                }

                TransactionResponse response =
                        transactionService.submitTransaction(request);

                TransactionStatus status = response.status();

                switch (status) {
                    case PROCESSED -> processed++;
                    case DUPLICATE -> duplicates++;
                    case PENDING_SEQUENCE, RECEIVED, PROCESSING, RETRY_PENDING -> pending++;
                    default -> failed++;
                }

                results.add(new BatchTransactionResult(
                        transactionId,
                        status.name(),
                        "Transaction handled successfully"
                ));

            } catch (Exception exception) {
                failed++;

                log.error("Batch transaction processing failed: {}",
                        transactionId, exception);

                results.add(new BatchTransactionResult(
                        transactionId,
                        "FAILED",
                        exception.getMessage() == null
                                ? "Processing failed"
                                : exception.getMessage()
                ));
            }
        }

        log.info(
                "Batch processing completed. Total={}, Processed={}, Duplicates={}, Pending={}, Failed={}",
                requests.size(), processed, duplicates, pending, failed
        );

        return new BatchProcessingSummary(
                requests.size(),
                processed,
                duplicates,
                pending,
                failed,
                results
        );
    }
}
