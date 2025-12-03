package com.acceleratedinsight.supplierclassification.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import lombok.Data;

@Entity
@Table(name = "supplier_master", schema = "streamlit", uniqueConstraints = { @UniqueConstraint(columnNames = "ref") })
@Data
public class ReferenceSupplierProfile {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;

	@Column(name = "ref", unique = true)
	private Long ref;

	@Column(name = "supplier_name", length = 100)
	private String supplierName;

	@Column(name = "supplier_master", length = 100)
	private String supplierMaster;

	@Column(length = 100)
	private String spend;

	@Column(length = 100)
	private String level0;

	@Column(length = 100)
	private String level1;

	@Column(length = 100)
	private String level2;

	@Column(name = "brief_description", columnDefinition = "TEXT")
	private String briefDescription;

	@Column(length = 100)
	private String offerings;

	@Column(name = "first_url", length = 255)
	private String firstUrl;

	@Column(length = 100)
	private String file;

	@Column(name = "core_list", length = 100)
	private String coreList;

	@Column(name = "index")
	private Long index;

}
