package com.acceleratedinsight.supplierclassification.repository;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;

import com.acceleratedinsight.supplierclassification.entity.EnrichedRefProfile;

public interface EnrichedRefProfileRepository extends JpaRepository<EnrichedRefProfile, Long> {

	List<EnrichedRefProfile> findByBatchId(String batchId);
}
