package com.acceleratedinsight.supplierclassification.repository;

import java.util.List;

import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import com.acceleratedinsight.supplierclassification.entity.ReferenceSupplier;

@Repository
public interface ReferenceSupplierRepository extends JpaRepository<ReferenceSupplier, Long> {

	@Query("""
			SELECT r FROM ReferenceSupplier r
			WHERE LOWER(r.supplierMaster)
			      LIKE LOWER(CONCAT('%', :name, '%'))
			""")
	List<ReferenceSupplier> findSimilarSuppliers(@Param("name") String name, Pageable pageable);

}
