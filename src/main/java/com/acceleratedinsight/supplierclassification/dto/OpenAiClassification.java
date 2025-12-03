package com.acceleratedinsight.supplierclassification.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@AllArgsConstructor
@NoArgsConstructor
public class OpenAiClassification {

	private String classification;
	private String briefDescription;
	private String fullText;
	private String offerings;
	private Double responseTime;
}
