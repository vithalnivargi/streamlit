package com.acceleratedinsight.supplierclassification.service;

import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.List;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestTemplate;

import com.acceleratedinsight.supplierclassification.dto.GoogleSearchResultDto;
import com.acceleratedinsight.supplierclassification.util.GoogleResultParserUtil;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

@Service
@RequiredArgsConstructor
@Slf4j
public class GoogleEnrichmentService {

	@Value("${external.google.api-key}")
	private String apiKey;

	@Value("${external.google.cse-id}")
	private String cseId;

	private final BlockedDomainService blockedDomainService;
	private final RestTemplate restTemplate = new RestTemplate();

	public GoogleSearchResultDto search(String companyName) {
		try {
			String q = URLEncoder.encode(companyName, StandardCharsets.UTF_8);
			String url = String.format("https://www.googleapis.com/customsearch/v1?q=%s&key=%s&cx=%s&num=10", q, apiKey,
					cseId);

			HttpHeaders headers = new HttpHeaders();
			headers.setAccept(List.of(MediaType.APPLICATION_JSON));
			HttpEntity<Void> entity = new HttpEntity<>(headers);

			ResponseEntity<String> resp = restTemplate.exchange(url, HttpMethod.GET, entity, String.class);

			if (!resp.getStatusCode().is2xxSuccessful() || resp.getBody() == null) {
				log.warn("Google CSE returned non-2xx for {} : {}", companyName, resp.getStatusCode());
				return GoogleResultParserUtil.emptyResult(companyName);
			}

			GoogleSearchResultDto rawResult = GoogleResultParserUtil.parseJson(resp.getBody(), companyName);
			return applyBlockedDomains(rawResult);

		} catch (Exception ex) {
			log.error("Google enrichment call failed for {}: {}", companyName, ex.getMessage(), ex);
			return GoogleResultParserUtil.emptyResult(companyName);
		}
	}

	private GoogleSearchResultDto applyBlockedDomains(GoogleSearchResultDto raw) {
		List<String> blocked = blockedDomainService.getActiveBlockedDomains();

		if (raw.getUrls() == null || raw.getUrls().isEmpty()) {
			return raw;
		}

		List<String> filteredUrls = raw.getUrls().stream().filter(url -> {
			String domain = GoogleResultParserUtil.extractDomain(url);
			return !blocked.contains(domain);
		}).toList();

		String newFirstUrl;
		if (filteredUrls.isEmpty()) {
			newFirstUrl = "";
		} else {
			newFirstUrl = GoogleResultParserUtil.chooseFirstUrlByName(filteredUrls, raw.getSupplierName());
		}

		return GoogleSearchResultDto.builder().supplierName(raw.getSupplierName()).titles(raw.getTitles())
				.snippets(raw.getSnippets()).urls(filteredUrls).firstUrl(newFirstUrl).build();
	}
}
