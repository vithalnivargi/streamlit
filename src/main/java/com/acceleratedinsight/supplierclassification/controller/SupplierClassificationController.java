package com.acceleratedinsight.supplierclassification.controller;

import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import com.acceleratedinsight.supplierclassification.dto.BatchInitiationResponse;
import com.acceleratedinsight.supplierclassification.entity.ProcessingBatch;
import com.acceleratedinsight.supplierclassification.service.FileUploadService;
import com.acceleratedinsight.supplierclassification.service.SupplierClassificationService;
import com.acceleratedinsight.supplierclassification.service.SupplierProcessingOrchestrator;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

@RestController
@RequestMapping("/api/v1/suppliers")
@Tag(name = "Supplier Processing", description = "APIs for supplier enrichment, matching, and classification")
@Slf4j
@RequiredArgsConstructor
public class SupplierClassificationController {

	private final SupplierProcessingOrchestrator processingOrchestrator;
	private final FileUploadService fileUploadService;
	private final SupplierClassificationService supplierClassificationService;

	@PostMapping(value = "/upload", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
	@Operation(summary = "Upload supplier file for processing")
	public ResponseEntity<BatchInitiationResponse> uploadSupplierFile(
			@Parameter(description = "Excel file containing supplier data", required = true) @RequestParam("file") MultipartFile file,
			@Parameter(description = "Processing mode: MANUAL or AUTOMATIC") @RequestParam(value = "mode", defaultValue = "MANUAL") ProcessingBatch.ProcessingMode mode) {

		try {
			log.info("Received file upload: {} with mode: {}", file.getOriginalFilename(), mode);

			if (!isValidExcelFile(file)) {
				return ResponseEntity.badRequest().body(BatchInitiationResponse.builder().success(false)
						.message("Invalid file format. Please upload an Excel file (.xlsx or .xls)").build());
			}

			BatchInitiationResponse response = fileUploadService.processUpload(file, mode);

			return ResponseEntity.ok(response);

		} catch (Exception e) {
			log.error("Error processing file upload", e);
			return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(BatchInitiationResponse.builder()
					.success(false).message("Failed to process file: " + e.getMessage()).build());
		}
	}

	@PostMapping("/database/matching")
	public ResponseEntity<BatchInitiationResponse> databaseMatching(@RequestParam("batchId") String batchId) {
		log.info("Database Matching called for batch {}", batchId);

		try {
			if (batchId == null || batchId.isBlank()) {
				log.warn("Database matching called with empty batchId");
				return ResponseEntity.badRequest().body(BatchInitiationResponse.builder().batchId(null).success(false)
						.message("batchId is required").build());
			}

			BatchInitiationResponse response = processingOrchestrator.runDatabaseMatching(batchId);
			return ResponseEntity.ok(response);

		} catch (Exception ex) {
			log.error("Error while running database matching for batch {}", batchId, ex);

			return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
					.body(BatchInitiationResponse.builder().batchId(batchId).success(false)
							.message("Failed to run database matching: " + ex.getMessage()).build());
		}
	}

	@PostMapping("/classification")
	public ResponseEntity<String> runStep3(@RequestParam String batchId) {
		try {
			log.info("Received request to run Step-3 classification for batch: {}", batchId);
			supplierClassificationService.runStep3Classification(batchId);
			return ResponseEntity.ok("Step-3 classification completed successfully for batch: " + batchId);
		} catch (Exception e) {
			log.error("Failed to run Step-3 classification for batch {}: {}", batchId, e.getMessage(), e);
			return ResponseEntity.status(500)
					.body("Failed to run Step-3 classification for batch: " + batchId + ". Error: " + e.getMessage());
		}
	}

	private boolean isValidExcelFile(MultipartFile file) {
		String filename = file.getOriginalFilename();
		return filename != null && (filename.endsWith(".xlsx") || filename.endsWith(".xls"));
	}
}
