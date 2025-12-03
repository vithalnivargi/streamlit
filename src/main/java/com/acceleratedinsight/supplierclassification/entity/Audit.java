package com.acceleratedinsight.supplierclassification.entity;

import java.time.LocalDateTime;

import org.hibernate.annotations.CreationTimestamp;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Index;
import jakarta.persistence.Table;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Entity
@Table(name = "audit", schema = "streamlit", indexes = {
		@Index(name = "idx_audit_processing_status", columnList = "processing_status") })
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class Audit {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	@Column(name = "audit_id")
	private Long auditId;

	@Column(name = "batch_id", length = 100, nullable = false)
	private String batchId;

	@Column(name = "processing_status", length = 50)
	private String processingStatus;

	@Column(name = "file_name", length = 500)
	private String fileName;

	@Column(name = "uploaded_by", length = 100)
	private String uploadedBy;

	@CreationTimestamp
	@Column(name = "uploaded_on", updatable = false)
	private LocalDateTime uploadedOn;
}
