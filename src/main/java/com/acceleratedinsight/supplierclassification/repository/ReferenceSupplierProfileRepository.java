package com.acceleratedinsight.supplierclassification.repository;

import java.util.List;
import java.util.Set;

import org.springframework.data.jpa.repository.JpaRepository;

import com.acceleratedinsight.supplierclassification.entity.ReferenceSupplierProfile;

public interface ReferenceSupplierProfileRepository extends JpaRepository<ReferenceSupplierProfile, Long> {

	List<ReferenceSupplierProfile> findByRefIn(Set<Long> refs);
}