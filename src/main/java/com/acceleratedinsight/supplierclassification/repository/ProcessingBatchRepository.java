package com.acceleratedinsight.supplierclassification.repository;
import java.util.List;
import java.util.Optional;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import com.acceleratedinsight.supplierclassification.entity.ProcessingBatch;

@Repository
public interface ProcessingBatchRepository extends JpaRepository<ProcessingBatch, Long> {
    Optional<ProcessingBatch> findByBatchId(String batchId);
    
    List<ProcessingBatch> findByStatus(ProcessingBatch.BatchStatus status);
    
    @Query("SELECT p FROM ProcessingBatch p ORDER BY p.createdAt DESC")
    Page<ProcessingBatch> findAllOrderByCreatedAtDesc(Pageable pageable);
    
    @Query("SELECT p FROM ProcessingBatch p WHERE p.status = :status ORDER BY p.createdAt DESC")
    Page<ProcessingBatch> findByStatusOrderByCreatedAtDesc(
        @Param("status") ProcessingBatch.BatchStatus status, Pageable pageable);
}