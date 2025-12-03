package com.acceleratedinsight.supplierclassification.util;

import java.net.URI;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;

import com.acceleratedinsight.supplierclassification.dto.GoogleSearchResultDto;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.google.common.net.InternetDomainName;

public class GoogleResultParserUtil {

	private static final ObjectMapper MAPPER = new ObjectMapper();

	private static final String[] PAGEMAP_SECTIONS = { "organization", "localbusiness", "corporation", "place",
			"thing" };

	private GoogleResultParserUtil() {
	}

	public static GoogleSearchResultDto parseJson(String jsonBody, String supplierName) {
		List<String> titles = new ArrayList<>();
		List<String> snippets = new ArrayList<>();
		List<String> urls = new ArrayList<>();

		try {
			JsonNode root = MAPPER.readTree(jsonBody);
			JsonNode items = root.path("items");

			if (!items.isArray()) {
				return emptyResult(supplierName);
			}

			Iterator<JsonNode> it = items.elements();
			while (it.hasNext()) {
				JsonNode item = it.next();

				String title = cleanText(item.path("title").asText(""));
				String snippet = cleanText(item.path("snippet").asText(""));
				String link = item.path("link").asText("").trim();

				// if (!link.isBlank() && !UrlValidator.isValidHttpUrl(link)) {
				// continue;
				// }

				JsonNode pagemap = item.path("pagemap");
				String companyType = extractCompanyType(pagemap, items);

				String snippetEntry = snippet;
				if (!companyType.isBlank()) {
					snippetEntry = snippet + ". " + companyType;
				}

				if (!title.isBlank()) {
					titles.add(title);
				}
				if (!snippetEntry.isBlank()) {
					snippets.add(snippetEntry);
				}
				if (!link.isBlank()) {
					urls.add(link);
				}
			}

			String firstUrl = chooseFirstUrlByName(urls, supplierName);

			return GoogleSearchResultDto.builder().supplierName(supplierName).titles(titles).snippets(snippets)
					.urls(urls).firstUrl(firstUrl).build();

		} catch (Exception e) {
			return emptyResult(supplierName);
		}
	}

	private static String extractCompanyType(JsonNode pagemap, JsonNode allItems) {
		if (pagemap == null || pagemap.isMissingNode()) {
			return "";
		}

		// Loop through ALL entries, like Python
		for (String section : PAGEMAP_SECTIONS) {
			JsonNode sectionNode = pagemap.path(section);

			if (sectionNode.isArray() && sectionNode.size() > 0) {
				for (JsonNode entry : sectionNode) {
					String name = entry.path("name").asText("");
					if (!name.isBlank()) {
						return cleanText(name);
					}
				}
			}
		}

		// Wikipedia fallback (already similar to Python)
		if (allItems != null && allItems.isArray()) {
			Iterator<JsonNode> it = allItems.elements();
			while (it.hasNext()) {
				JsonNode item = it.next();
				String link = item.path("link").asText("").toLowerCase();

				if (link.contains("wikipedia")) {
					String snippet = item.path("snippet").asText("");
					if (!snippet.isBlank()) {
						return cleanText(snippet);
					}
				}
			}
		}

		return "";
	}

	public static GoogleSearchResultDto emptyResult(String supplierName) {
		return GoogleSearchResultDto.builder().supplierName(supplierName).titles(List.of()).snippets(List.of())
				.urls(List.of()).firstUrl("").build();
	}

	public static String cleanText(String text) {
		if (text == null) {
			return "";
		}

		String t = text.trim();
		if (t.equalsIgnoreCase("n/a")) {
			return "";
		}

		// Same regex behaviour as Python
		t = t.replaceAll("\\s*\\|\\s*", " "); // remove " | "
		t = t.replaceAll("\\.{2,}", "."); // collapse multiple dots
		t = t.replaceAll("[^a-zA-Z0-9,.()&%$£@!?:;'\\s-]", ""); // remove unwanted chars

		t = t.trim();

		// Approximate Python .title()
		if (t.isEmpty()) {
			return "";
		}

		String[] words = t.toLowerCase().split("\\s+");
		StringBuilder sb = new StringBuilder();
		for (String w : words) {
			if (w.isEmpty())
				continue;
			sb.append(Character.toUpperCase(w.charAt(0)));
			if (w.length() > 1) {
				sb.append(w.substring(1));
			}
			sb.append(' ');
		}
		return sb.toString().trim();
	}

	/**
	 * Extracts the root domain exactly like Python's tldextract. Examples:
	 * https://sub.example.com/path -> example.com https://something.gov.in ->
	 * something.gov.in https://shop.amazon.co.uk -> amazon.co.uk
	 */
	public static String extractDomain(String url) {
		if (url == null || url.isBlank()) {
			return "";
		}
		try {
			URI uri = new URI(url);
			String host = uri.getHost();
			if (host == null) {
				return "";
			}

			host = host.toLowerCase();
			if (host.startsWith("www.")) {
				host = host.substring(4);
			}

			try {
				InternetDomainName domainName = InternetDomainName.from(host);
				if (domainName.isUnderPublicSuffix()) {
					return domainName.topPrivateDomain().toString();
				} else if (domainName.hasPublicSuffix()) {
					return domainName.toString();
				} else {
					return host;
				}
			} catch (Exception e) {
				// fallback if invalid domain
				return host;
			}

		} catch (Exception e) {
			return "";
		}
	}

	public static String chooseFirstUrlByName(List<String> urls, String companyName) {
		if (urls == null || urls.isEmpty()) {
			return "";
		}

		List<String> validDomains = new ArrayList<>();
		for (String url : urls) {
			String domain = extractDomain(url);
			if (!domain.isBlank()) {
				validDomains.add(domain);
			}
		}

		if (validDomains.isEmpty()) {
			return "";
		}

		String companyClean = companyName == null ? "" : companyName.replaceAll("\\s+", "").toLowerCase();

		for (String domain : validDomains) {
			if (!companyClean.isBlank() && domain.replace(".", "").contains(companyClean)) {
				return "www." + domain;
			}
		}

		return "www." + validDomains.get(0);
	}

	public static String joinWithNewlines(List<String> values) {
		if (values == null || values.isEmpty()) {
			return "";
		}
		return String.join("\n", values);
	}
}
