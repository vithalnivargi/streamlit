package com.acceleratedinsight.supplierclassification.dto;

import java.util.List;

import lombok.Builder;
import lombok.Data;

@Data
@Builder
public class GoogleSearchResultDto {
	private String supplierName;
	private List<String> titles;
	private List<String> snippets;
	private List<String> urls;
	private String firstUrl;
}
