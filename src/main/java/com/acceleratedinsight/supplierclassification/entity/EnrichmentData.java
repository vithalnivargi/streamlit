package com.acceleratedinsight.supplierclassification.entity;

import java.time.LocalDateTime;

import org.hibernate.annotations.CreationTimestamp;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Index;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Entity
@Table(name = "enrichment_data", schema = "streamlit", indexes = {
		@Index(name = "idx_enrichment_batch", columnList = "batch_id"),
		@Index(name = "idx_enrichment_supplier_input", columnList = "supplier_input_id") })
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class EnrichmentData {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;

	@ManyToOne(fetch = FetchType.LAZY)
	@JoinColumn(name = "supplier_input_id", nullable = false)
	private SupplierInput supplierInput;

	@Column(name = "supplier_name", length = 1000)
	private String supplierName;

	@Column(name = "titles", columnDefinition = "TEXT")
	private String titles;

	@Column(name = "snippets", columnDefinition = "TEXT")
	private String snippets;

	@Column(name = "urls", columnDefinition = "TEXT")
	private String urls;

	@Column(name = "first_url", length = 1000)
	private String firstUrl;

	@CreationTimestamp
	@Column(name = "created_at")
	private LocalDateTime createdAt;

	@Column(name = "batch_id", length = 100, nullable = false)
	private String batchId;

	@Column(name = "enrichment_source", length = 50)
	private String enrichmentSource; // or an enum if you want
}
