package com.acceleratedinsight.supplierclassification.entity;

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
@Table(name = "supplier_input", schema = "streamlit", indexes = {
		@Index(name = "idx_supplier_input_batch", columnList = "batch_id"),
		@Index(name = "idx_supplier_input_name", columnList = "supplier_name") })
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class SupplierInput {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	@Column(name = "id")
	private Long id;

	@Column(name = "supplier_name", nullable = false, length = 500)
	private String supplierName;

	@Column(name = "batch_id", nullable = false, length = 100)
	private String batchId;

}
