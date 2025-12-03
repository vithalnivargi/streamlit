package com.acceleratedinsight.supplierclassification.repository;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;

import com.acceleratedinsight.supplierclassification.entity.SupplierInput;

public interface SupplierInputRepository extends JpaRepository<SupplierInput, Long> {
	List<SupplierInput> findByBatchId(String batchId);
}
