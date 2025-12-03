package com.acceleratedinsight.supplierclassification.entity;

import java.time.LocalDateTime;

import org.hibernate.annotations.CreationTimestamp;

import jakarta.persistence.*;
import lombok.*;

@Entity
@Table(name = "enriched_ref_profile", schema = "streamlit", indexes = {
		@Index(name = "idx_batch_id_enriched", columnList = "batch_id") })
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class EnrichedRefProfile {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;

	@Column(name = "batch_id", length = 100)
	private String batchId;

	@Column(name = "supplier_name", length = 1000)
	private String supplierName;

	@Column(name = "title", columnDefinition = "TEXT")
	private String title;

	@Column(name = "snippet", columnDefinition = "TEXT")
	private String snippet;

	@Column(name = "original_url", columnDefinition = "TEXT")
	private String originalUrl;

	@Column(name = "first_url", length = 1000)
	private String firstUrl;

	@Column(name = "matched_supplier_master", length = 1000)
	private String matchedSupplierMaster;

	@Column(name = "matched_first_url", length = 1000)
	private String matchedFirstUrl;

	@Column(name = "matched_ref")
	private Long matchedRef;

	@Column(name = "similarity_score")
	private Double similarityScore;

	@Column(name = "match_status", length = 100)
	private String matchStatus;

	@Column(name = "blocked_url")
	private String blockedUrl;

	@Column(name = "name_similarity_on_url_match")
	private Double nameSimilarityOnUrlMatch;

	@Column(name = "supplier_name_profile", length = 1000)
	private String supplierNameProfile;

	@Column(name = "input_supplier_name", length = 1000)
	private String inputSupplierName;

	@Column(name = "supplier_master", length = 1000)
	private String supplierMaster;

	@Column(name = "brief_description", columnDefinition = "TEXT")
	private String briefDescription;

	@Column(name = "offerings", columnDefinition = "TEXT")
	private String offerings;

	@Column(name = "level1")
	private String level1;

	@Column(name = "level2")
	private String level2;

	@Column(name = "ref")
	private Long ref;

	@Column(name = "category")
	private String category;

	@Column(name = "subcategory")
	private String subcategory;

	@Column(name = "supplier_classification")
	private String supplierClassification;

	@CreationTimestamp
	@Column(name = "created_at")
	private LocalDateTime createdAt;
}
