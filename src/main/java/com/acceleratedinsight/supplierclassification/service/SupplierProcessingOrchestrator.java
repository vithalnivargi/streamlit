package com.acceleratedinsight.supplierclassification.service;

import java.time.LocalDateTime;
import java.util.List;

import org.springframework.stereotype.Service;

import com.acceleratedinsight.supplierclassification.dto.BatchInitiationResponse;
import com.acceleratedinsight.supplierclassification.dto.DatabaseMatchingResult;
import com.acceleratedinsight.supplierclassification.dto.GoogleSearchResultDto;
import com.acceleratedinsight.supplierclassification.entity.Audit;
import com.acceleratedinsight.supplierclassification.entity.EnrichmentData;
import com.acceleratedinsight.supplierclassification.entity.SupplierInput;
import com.acceleratedinsight.supplierclassification.repository.AuditRepository;
import com.acceleratedinsight.supplierclassification.repository.EnrichmentDataRepository;
import com.acceleratedinsight.supplierclassification.repository.SupplierInputRepository;
import com.acceleratedinsight.supplierclassification.util.GoogleResultParserUtil;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

@Service
@RequiredArgsConstructor
@Slf4j
public class SupplierProcessingOrchestrator {

    private final SupplierInputRepository supplierInputRepository;
    private final GoogleEnrichmentService googleEnrichmentService;
    private final EnrichmentDataRepository enrichmentDataRepository;
    private final DatabaseMatchingService databaseMatchingService;

    public void googleEnrichment(String batchId) {
        log.info("Orchestrator: Starting Step1 enrichment for batch {}", batchId);

        List<SupplierInput> suppliers = supplierInputRepository.findByBatchId(batchId);
        
        log.info("Supplier Names from the supplier input table : {}",suppliers);

        for (SupplierInput s : suppliers) {
            try {
                GoogleSearchResultDto result = googleEnrichmentService.search(s.getSupplierName());

                EnrichmentData ed = EnrichmentData.builder()
                        .supplierInput(s)
                        .supplierName(result.getSupplierName())
                        .batchId(batchId)
                        .titles(GoogleResultParserUtil.joinWithNewlines(result.getTitles()))
                        .snippets(GoogleResultParserUtil.joinWithNewlines(result.getSnippets()))
                        .urls(GoogleResultParserUtil.joinWithNewlines(result.getUrls()))
                        .firstUrl(result.getFirstUrl())
                        .enrichmentSource("GOOGLE_SEARCH")
                        .build();

                enrichmentDataRepository.save(ed);

                Thread.sleep(2200L);

            } catch (Exception ex) {
                log.error("Enrichment failed for supplier {}: {}", s.getSupplierName(), ex.getMessage(), ex);
            }
        }

        log.info("Google enrichment completed for batch {}", batchId);
    }


	public BatchInitiationResponse runDatabaseMatching(String batchId) {
		log.info("Database Matching requested for batch {}", batchId);

		DatabaseMatchingResult stats = databaseMatchingService.runDatabaseMatching(batchId);

		String msg = String.format("Database Matching Completed. total=%d, matched=%d, noMatch=%d, enrichedProfiles=%d",
				stats.getTotalRecords(), stats.getMatchedRecords(), stats.getNoMatchRecords(),
				stats.getEnrichedProfiles());

		log.info("Database matching summary for batch {} -> {}", batchId, msg);

		return BatchInitiationResponse.builder().success(true).batchId(batchId).message(msg)
				.totalRecords((int) stats.getTotalRecords()).fileName(null).createdAt(LocalDateTime.now()).build();
	}

}