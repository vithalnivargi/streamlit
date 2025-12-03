package com.acceleratedinsight.supplierclassification.util;

import java.net.URI;
import java.text.Normalizer;
import java.util.Set;

public class TextUtil {

	private TextUtil() {
	}

	/**
	 * Java equivalent of Python _normalize_text_fast.
	 */
	public static String normalizeFast(String text) {
		if (text == null) {
			return "";
		}
		String t = text.trim().toLowerCase();

		// remove accents
		t = Normalizer.normalize(t, Normalizer.Form.NFD).replaceAll("\\p{M}", "");

		// replace punctuation with space
		t = t.replaceAll("[.,'\"/\\-()]", " ");

		// remove company suffixes
		t = t.replaceAll("\\b(ltd|limited|plc|inc|co|corp|corporation|llc|gmbh|sa|bv|ag|srl|s\\.a\\.)\\b", "");

		// collapse spaces
		t = t.replaceAll(" +", " ");
		return t.trim();
	}

	/**
	 * Approximate Python _extract_clean_domain_fast: turn URL into "domain.suffix"
	 * (e.g., "amazon.com").
	 */
	public static String extractCleanDomain(String url) {
		if (url == null || url.isBlank()) {
			return "";
		}
		try {
			if (!url.startsWith("http")) {
				url = "http://" + url;
			}
			URI uri = new URI(url);
			String host = uri.getHost();
			if (host == null) {
				return "";
			}
			host = host.toLowerCase();
			if (host.startsWith("www.")) {
				host = host.substring(4);
			}
			String[] parts = host.split("\\.");
			if (parts.length >= 2) {
				return parts[parts.length - 2] + "." + parts[parts.length - 1];
			}
			return host;
		} catch (Exception e) {
			return "";
		}
	}

	/**
	 * Java equivalent of Python _is_blocked_fast: True if domain is in blocked list
	 * OR tld is gov/edu. Returns "Yes"/"No" to match Python Excel output.
	 */
	public static String isBlockedFast(String url, Set<String> blockedDomains) {
		if (url == null || url.isBlank()) {
			return "No";
		}

		String domain = extractCleanDomain(url);
		if (domain.isEmpty()) {
			return "No";
		}

		if (blockedDomains.contains(domain)) {
			return "Yes";
		}

		String[] parts = domain.split("\\.");
		if (parts.length >= 2) {
			String tld = parts[parts.length - 1];
			if ("gov".equalsIgnoreCase(tld) || "edu".equalsIgnoreCase(tld)) {
				return "Yes";
			}
		}

		return "No";
	}
}
