package com.acceleratedinsight.supplierclassification.dto;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.Data;

@Data
public class GPTClassificationResult {

	private String companyType;
	private String offerings;
	private String description;
	private double confidence;

	public static GPTClassificationResult fromJson(String json) {
		GPTClassificationResult r = new GPTClassificationResult();

		try {
			ObjectMapper mapper = new ObjectMapper();
			JsonNode root = mapper.readTree(json);

			String text = root.path("choices").get(0).path("message").path("content").asText("");

			JsonNode j = mapper.readTree(text);

			r.setCompanyType(j.path("company_type").asText(""));
			r.setOfferings(j.path("offerings").asText(""));
			r.setDescription(j.path("description").asText(""));
			r.setConfidence(j.path("confidence").asDouble(0.0));

		} catch (Exception ex) {
			r.setCompanyType("");
			r.setOfferings("");
			r.setDescription("");
			r.setConfidence(0.0);
		}

		return r;
	}
}
