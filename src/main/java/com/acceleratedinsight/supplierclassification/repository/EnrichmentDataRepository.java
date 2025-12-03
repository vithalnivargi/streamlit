package com.acceleratedinsight.supplierclassification.repository;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import com.acceleratedinsight.supplierclassification.entity.Audit;
import com.acceleratedinsight.supplierclassification.entity.EnrichmentData;

@Repository
public interface EnrichmentDataRepository extends JpaRepository<EnrichmentData, Long> {
	Optional<EnrichmentData> findBySupplierName(Audit supplierName);

	List<EnrichmentData> findByBatchId(String batchId);
}