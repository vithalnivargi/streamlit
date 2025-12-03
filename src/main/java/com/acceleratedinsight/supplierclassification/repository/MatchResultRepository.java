package com.acceleratedinsight.supplierclassification.repository;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;

import com.acceleratedinsight.supplierclassification.entity.MatchResult;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface MatchResultRepository extends JpaRepository<MatchResult, Long> {

	List<MatchResult> findByBatchId(String batchId);

	List<MatchResult> findByBatchIdAndMatchStatus(String batchId, String matchStatus);

	@Query("SELECT m FROM MatchResult m JOIN FETCH m.enrichmentData WHERE m.batchId = :batchId AND m.matchStatus = 'No Match'")
	List<MatchResult> findUnmatchedWithEnrichment(@Param("batchId") String batchId);

}
