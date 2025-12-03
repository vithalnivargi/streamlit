//package com.acceleratedinsight.supplierclassification.repository;
//
//import java.util.List;
//import java.util.Optional;
//
//import org.springframework.data.jpa.repository.JpaRepository;
//import org.springframework.data.jpa.repository.Query;
//import org.springframework.data.repository.query.Param;
//import org.springframework.stereotype.Repository;
//
//import com.acceleratedinsight.supplierclassification.entity.Classification;
//import com.acceleratedinsight.supplierclassification.entity.SupplierMaster;
//
//@Repository
//public interface ClassificationRepository extends JpaRepository<Classification, Long> {
//    List<Classification> findBySupplier(SupplierMaster supplier);
//    
//    @Query("SELECT c FROM Classification c WHERE c.supplier = :supplier AND c.isPrimary = true")
//    Optional<Classification> findPrimaryBySupplier(@Param("supplier") SupplierMaster supplier);
//    
//    @Query("SELECT c FROM Classification c WHERE c.supplier.batchId = :batchId")
//    List<Classification> findByBatchId(@Param("batchId") String batchId);
//}
