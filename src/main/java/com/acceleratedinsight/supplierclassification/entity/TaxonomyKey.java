package com.acceleratedinsight.supplierclassification.entity;

import java.io.Serializable;

import lombok.Data;

@Data
public class TaxonomyKey implements Serializable {
	private String category;
	private String subCategory;
}
