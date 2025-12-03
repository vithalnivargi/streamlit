package com.acceleratedinsight.supplierclassification.entity;

import java.time.LocalDateTime;

import org.hibernate.annotations.CreationTimestamp;

import jakarta.persistence.*;
import lombok.*;

@Entity
@Table(name = "match_result", schema = "streamlit", indexes = {
		@Index(name = "idx_batch_id_match", columnList = "batch_id"),
		@Index(name = "idx_supplier_name_match", columnList = "supplier_name") })
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class MatchResult {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;

	@Column(name = "batch_id", length = 100)
	private String batchId;

	@ManyToOne
	@JoinColumn(name = "enrichment_id", nullable = false)
	private EnrichmentData enrichmentData;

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

	@CreationTimestamp
	@Column(name = "created_at")
	private LocalDateTime createdAt;
}
