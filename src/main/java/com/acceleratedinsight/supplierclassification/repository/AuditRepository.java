package com.acceleratedinsight.supplierclassification.repository;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import com.acceleratedinsight.supplierclassification.entity.Audit;

@Repository
public interface AuditRepository extends JpaRepository<Audit, Long> {

	List<Audit> findByBatchId(String batchId);

//	Page<SupplierMaster> findByBatchId(String batchId, Pageable pageable);

//    @Query("SELECT s FROM Supplier s WHERE s.batchId = :batchId AND s.processingStatus = :status")
//    List<SupplierMaster> findByBatchIdAndStatus(@Param("batchId") String batchId,
//                                          @Param("status") SupplierMaster.ProcessingStatus status);
//    
//	Optional<SupplierMaster> findByNameAndBatchId(String name, String batchId);

//	@Query("SELECT COUNT(s) FROM Supplier s WHERE s.batchId = :batchId")
//	long countByBatchId(@Param("batchId") String batchId);

//    @Query("SELECT COUNT(s) FROM Supplier s WHERE s.batchId = :batchId AND s.processingStatus = :status")
//    long countByBatchIdAndStatus(@Param("batchId") String batchId,
//                                @Param("status") SupplierMaster.ProcessingStatus status);

}
