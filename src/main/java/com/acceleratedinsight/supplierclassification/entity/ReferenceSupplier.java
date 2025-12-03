package com.acceleratedinsight.supplierclassification.entity;

import jakarta.persistence.*;
import lombok.Data;

@Entity
@Table(name = "supplier_reference", schema = "streamlit")
@Data
public class ReferenceSupplier {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;

	@Column(name = "supplier_master", length = 100)
	private String supplierMaster;

	@Column(name = "first_url", length = 255)
	private String firstUrl;

	@Column(name = "ref")
	private Long ref;

	@Column(name = "count")
	private Long count;

}
