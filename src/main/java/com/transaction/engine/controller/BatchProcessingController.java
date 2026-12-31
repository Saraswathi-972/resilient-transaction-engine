
package com.transaction.engine.controller;

import com.transaction.engine.model.dto.BatchProcessingSummary;
import com.transaction.engine.service.BatchProcessingService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/api/v1/batch")
public class BatchProcessingController {

    private static final Logger log =
            LoggerFactory.getLogger(BatchProcessingController.class);

    private final BatchProcessingService batchProcessingService;

    public BatchProcessingController(
            BatchProcessingService batchProcessingService) {
        this.batchProcessingService = batchProcessingService;
    }

    @PostMapping("/process")
    public ResponseEntity<?> processBatch(
            @RequestParam(defaultValue = "transactions.json") String fileName) {

        try {
            BatchProcessingSummary summary =
                    batchProcessingService.processBatch(fileName);

            return ResponseEntity.ok(summary);

        } catch (Exception exception) {

            log.error("Batch processing failed for file: {}", fileName,
                    exception);

            return ResponseEntity.internalServerError().body(
                    Map.of(
                            "error", "Batch processing failed",
                            "message", exception.getMessage() == null
                                    ? "Unknown error"
                                    : exception.getMessage()
                    )
            );
        }
    }
}
