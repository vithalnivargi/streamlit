package com.acceleratedinsight.supplierclassification.repository;

import com.acceleratedinsight.supplierclassification.entity.SupplierClassification;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface SupplierClassificationRepository extends JpaRepository<SupplierClassification, Long> {
	
 }