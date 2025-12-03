package com.acceleratedinsight.supplierclassification.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import com.acceleratedinsight.supplierclassification.entity.Taxonomy;
import com.acceleratedinsight.supplierclassification.entity.TaxonomyKey;

@Repository
public interface TaxonomyRepository extends JpaRepository<Taxonomy, TaxonomyKey> {
}