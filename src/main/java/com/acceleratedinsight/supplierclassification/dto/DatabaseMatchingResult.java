package com.acceleratedinsight.supplierclassification.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class DatabaseMatchingResult {
	private String batchId;
	private long totalRecords;
	private long matchedRecords;
	private long noMatchRecords;
	private long enrichedProfiles;
}