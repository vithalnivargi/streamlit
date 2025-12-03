package com.acceleratedinsight.supplierclassification.repository;

import com.acceleratedinsight.supplierclassification.entity.BlockedDomain;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface BlockedDomainRepository extends JpaRepository<BlockedDomain, Long> {
    Optional<BlockedDomain> findByDomain(String domain);
    
    @Query("SELECT b.domain FROM BlockedDomain b WHERE b.isActive = true")
    List<String> findAllActiveDomains();
    
    boolean existsByDomainAndIsActive(String domain, Boolean isActive);
}