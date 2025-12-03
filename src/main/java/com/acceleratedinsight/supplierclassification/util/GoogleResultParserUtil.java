package com.acceleratedinsight.supplierclassification.util;

import java.net.URI;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.Locale;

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

				String rawTitle = item.path("title").asText("");
				String rawSnippet = item.path("snippet").asText("");
				String link = item.path("link").asText("").trim();

				String title = cleanText(rawTitle);
				String snippet = cleanText(rawSnippet);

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

			return GoogleSearchResultDto.builder().supplierName(supplierName).titles(titles).snippets(snippets)
					.urls(urls).firstUrl("").build();

		} catch (Exception e) {
			return emptyResult(supplierName);
		}
	}

	private static String extractCompanyType(JsonNode pagemap, JsonNode allItems) {
		if (pagemap == null || pagemap.isMissingNode()) {
			return "";
		}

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

		if (allItems != null && allItems.isArray()) {
			Iterator<JsonNode> it = allItems.elements();
			while (it.hasNext()) {
				JsonNode item = it.next();
				String link = item.path("link").asText("").toLowerCase(Locale.ROOT);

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

		t = t.replaceAll("\\s*\\|\\s*", " ");
		t = t.replaceAll("\\.{2,}", ".");
		t = t.replaceAll("[^a-zA-Z0-9,.()&%$£@!?:;'\\s-]", "");

		t = t.trim();
		if (t.isEmpty()) {
			return "";
		}

		StringBuilder sb = new StringBuilder(t.length());
		boolean startOfWord = true;

		for (char c : t.toLowerCase(Locale.ROOT).toCharArray()) {
			if (Character.isWhitespace(c)) {
				startOfWord = true;
				sb.append(c);
			} else if (startOfWord) {
				sb.append(Character.toUpperCase(c));
				startOfWord = false;
			} else {
				sb.append(c);
			}
		}
		return sb.toString().trim();
	}

	/**
	 * Extracts the root domain like Python's tldextract:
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

			host = host.toLowerCase(Locale.ROOT);
			if (host.startsWith("www.")) {
				host = host.substring(4);
			}

			try {
				InternetDomainName domainName = InternetDomainName.from(host);
				if (domainName.isUnderPublicSuffix()) {
					return domainName.topPrivateDomain().toString().toLowerCase(Locale.ROOT);
				} else if (domainName.hasPublicSuffix()) {
					return domainName.toString().toLowerCase(Locale.ROOT);
				} else {
					return host;
				}
			} catch (Exception e) {
				return host;
			}

		} catch (Exception e) {
			return "";
		}
	}

	/**
	 * This is the closest equivalent to Python's extract_first_url:
	 *
	 * - Ignore non-URL / invalid strings. - Skip blocked domains. - Convert each
	 * URL into a domain via extractDomain(). - Prefer a domain that contains the
	 * cleaned supplier name. - Otherwise, return the first valid domain.
	 */
	public static String chooseFirstUrlWithBlockedDomains(List<String> urls, String companyName,
			List<String> blockedDomains) {
		if (urls == null || urls.isEmpty()) {
			return "";
		}

		List<String> validDomains = new ArrayList<>();

		for (String url : urls) {
			if (url == null || url.isBlank()) {
				continue;
			}
			String trimmed = url.trim();

			String lower = trimmed.toLowerCase(Locale.ROOT);
			if (!(lower.startsWith("http://") || lower.startsWith("https://"))) {
				continue;
			}

			String domain = extractDomain(trimmed);
			if (domain.isBlank()) {
				continue;
			}

			if (blockedDomains != null && blockedDomains.contains(domain)) {
				continue;
			}

			validDomains.add(domain);
		}

		if (validDomains.isEmpty()) {
			return "";
		}

		String companyClean = companyName == null ? ""
				: companyName.replaceAll("[^a-zA-Z0-9]", "").toLowerCase(Locale.ROOT);

		for (String domain : validDomains) {
			String d = domain.replace(".", "").toLowerCase(Locale.ROOT);
			if (!companyClean.isBlank() && d.contains(companyClean)) {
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
