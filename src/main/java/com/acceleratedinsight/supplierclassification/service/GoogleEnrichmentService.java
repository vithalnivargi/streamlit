package com.acceleratedinsight.supplierclassification.service;

import java.net.URI;
import java.util.List;
import java.util.Locale;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestTemplate;
import org.springframework.web.util.UriComponentsBuilder;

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

	private static final String GOOGLE_CSE_BASE_URL = "https://www.googleapis.com/customsearch/v1";

	public GoogleSearchResultDto search(String companyName) {
		try {
			// Raw supplier name – should match Python
			log.info("Google enrichment search query (raw): '{}'", companyName);

			// Build URI: Spring will encode spaces, '&', etc. once.
			URI uri = UriComponentsBuilder.fromHttpUrl(GOOGLE_CSE_BASE_URL).queryParam("q", companyName) // raw value
					.queryParam("key", apiKey).queryParam("cx", cseId).queryParam("num", 10).build() // build with raw
																										// values
					.encode() // encode them
					.toUri();

			log.info("Google URI used for request: {}", uri);

			HttpHeaders headers = new HttpHeaders();
			headers.setAccept(List.of(MediaType.APPLICATION_JSON));
			HttpEntity<Void> entity = new HttpEntity<>(headers);

			ResponseEntity<String> resp = restTemplate.exchange(uri, HttpMethod.GET, entity, String.class);

			if (!resp.getStatusCode().is2xxSuccessful() || resp.getBody() == null) {
				log.warn("Google CSE returned non-2xx for {} : {}", companyName, resp.getStatusCode());
				return GoogleResultParserUtil.emptyResult(companyName);
			}

			GoogleSearchResultDto parsed = GoogleResultParserUtil.parseJson(resp.getBody(), companyName);

			List<String> blockedDomains = blockedDomainService.getActiveBlockedDomains().stream()
					.filter(d -> d != null && !d.isBlank()).map(d -> d.toLowerCase(Locale.ROOT).trim()).toList();

			String firstUrl = GoogleResultParserUtil.chooseFirstUrlWithBlockedDomains(parsed.getUrls(),
					parsed.getSupplierName(), blockedDomains);

			return GoogleSearchResultDto.builder().supplierName(parsed.getSupplierName()).titles(parsed.getTitles())
					.snippets(parsed.getSnippets()).urls(parsed.getUrls()).firstUrl(firstUrl).build();

		} catch (Exception ex) {
			log.error("Google enrichment call failed for {}: {}", companyName, ex.getMessage(), ex);
			return GoogleResultParserUtil.emptyResult(companyName);
		}
	}
}
