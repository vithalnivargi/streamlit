package com.acceleratedinsight.supplierclassification.service;

import java.io.IOException;
import java.time.Instant;
import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import com.acceleratedinsight.supplierclassification.dto.BatchInitiationResponse;
import com.acceleratedinsight.supplierclassification.entity.Audit;
import com.acceleratedinsight.supplierclassification.entity.ProcessingBatch;
import com.acceleratedinsight.supplierclassification.entity.SupplierInput;
import com.acceleratedinsight.supplierclassification.repository.AuditRepository;
import com.acceleratedinsight.supplierclassification.repository.SupplierInputRepository;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

@Service
@RequiredArgsConstructor
@Slf4j
public class FileUploadService {

	private final AuditRepository auditRepository;
	private final ExcelReaderService excelReaderService;
	private final SupplierProcessingOrchestrator orchestrator;
	private final SupplierInputRepository supplierInputRepository;

	public BatchInitiationResponse processUpload(MultipartFile file, ProcessingBatch.ProcessingMode mode) {

		try {
			String batchId = "BATCH-" + Instant.now().toEpochMilli() + "-"
					+ UUID.randomUUID().toString().substring(0, 8);

			String origFilename = file.getOriginalFilename() != null ? file.getOriginalFilename() : "input.xlsx";

			List<String> supplierNames = excelReaderService.extractSupplierNames(file.getInputStream());
			log.info("{} suppliers found in file {} for batch {}", supplierNames.size(), origFilename, batchId);

			Audit audit = Audit.builder().batchId(batchId).fileName(origFilename).processingStatus("UPLOADED")
					.uploadedBy(null) // fill if you have user info
					.build();
			auditRepository.save(audit);

			log.info("Audit rows saved for batch {}", batchId);
			
			List<SupplierInput> inputs = supplierNames.stream()
                    .map(name -> SupplierInput.builder()
                            .batchId(batchId)
                            .supplierName(name)
                            .build())
                    .toList();

            supplierInputRepository.saveAll(inputs);
            
            log.info("Supplier_input rows saved for batch {}", batchId);

			try {
				log.info("Starting Google enrichment for batch {}", batchId);

				orchestrator.googleEnrichment(batchId);

				log.info("Google enrichment successfully completed for batch {}", batchId);

			} catch (Exception e) {
				log.error("Google enrichment failed for batch {}. Reason: {}", batchId, e.getMessage(), e);
			}

			log.info("Enrichment completed for batch {}", batchId);

			String message;

			if (mode == ProcessingBatch.ProcessingMode.AUTOMATIC) {
				log.info("starting database matching for batch {}", batchId);

				try {
					log.info("Starting Database matching for batch {}", batchId);

					orchestrator.runDatabaseMatching(batchId);

					log.info("Database matching successfully completed for batch {}", batchId);

				} catch (Exception e) {
					log.error("Database matching failed for batch {}. Reason: {}", batchId, e.getMessage(), e);
				}

				log.info("Matching completed for batch {}", batchId);

				message = "Google enrichment and database matching completed.";
			} else {
				message = "File uploaded and google enrichment completed."
						+ "You can now call /api/v1/suppliers/database/matching?batchId=" + batchId;
			}

			return BatchInitiationResponse.builder().success(true).batchId(batchId).message(message)
					.totalRecords(supplierNames.size()).fileName(origFilename).createdAt(LocalDateTime.now()).build();

		} catch (IOException e) {
			log.error("File save error", e);
			return BatchInitiationResponse.builder().success(false)
					.message("Failed to save uploaded file: " + e.getMessage()).build();
		} catch (Exception ex) {
			log.error("Processing error", ex);
			return BatchInitiationResponse.builder().success(false)
					.message("Failed to initiate processing: " + ex.getMessage()).build();
		}
	}
}
