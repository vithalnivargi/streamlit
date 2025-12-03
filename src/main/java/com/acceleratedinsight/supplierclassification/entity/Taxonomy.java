package com.acceleratedinsight.supplierclassification.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.IdClass;
import jakarta.persistence.Table;
import lombok.Data;

@Entity
@Table(name = "taxonomy", schema = "streamlit")
@Data
@IdClass(TaxonomyKey.class)
public class Taxonomy {

	@Id
	@Column(name = "category", nullable = false, length = 255)
	private String category;

	@Id
	@Column(name = "sub_category", nullable = false, length = 255)
	private String subCategory;
}
