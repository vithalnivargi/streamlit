package com.acceleratedinsight.supplierclassification.service;

import com.acceleratedinsight.supplierclassification.entity.MatchResult;
import com.acceleratedinsight.supplierclassification.entity.SupplierClassification;
import com.acceleratedinsight.supplierclassification.entity.Taxonomy;
import com.acceleratedinsight.supplierclassification.repository.MatchResultRepository;
import com.acceleratedinsight.supplierclassification.repository.SupplierClassificationRepository;
import com.acceleratedinsight.supplierclassification.repository.TaxonomyRepository;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.text.similarity.JaroWinklerSimilarity;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.Duration;
import java.time.Instant;
import java.util.*;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Slf4j
public class SupplierClassificationService {

	private final MatchResultRepository matchResultRepo;
	private final TaxonomyRepository taxonomyRepo;
	private final SupplierClassificationRepository supplierClassificationRepo;
	private final OpenAIClassificationService openAiService;

	private final Map<String, Double> confidenceScores = Map.of("Exact", 1.00, "Fuzzy", 0.99, "GPT-Suggested from List",
			0.95, "GPT-Suggested from List (Fuzzy)", 0.70, "Suggested by GPT (Unlisted)", 0.55, "Unmatched", 0.30,
			"Error", 0.30);

	private final JaroWinklerSimilarity jw = new JaroWinklerSimilarity();

	private static final Set<String> REMOVE_LEADING = Set.of("residential", "commercial", "corporate", "government",
			"public", "private");

	private static final Set<String> REMOVE_ANY = Set.of("global", "innovative", "leader", "leading", "company", "firm",
			"organisation", "co", "corporation", "business", "solutions");

	@Transactional
	public void runStep3Classification(String batchId) {
		log.info("Step 3: Starting Supplier Classification for batch {}", batchId);

		List<MatchResult> unmatched = matchResultRepo.findUnmatchedWithEnrichment(batchId);
		if (unmatched == null || unmatched.isEmpty()) {
			log.info("No unmatched records for batch {}", batchId);
			return;
		}

		List<Taxonomy> taxonomyList = taxonomyRepo.findAll();
		List<String> subcategories = taxonomyList.stream().map(Taxonomy::getSubCategory).filter(Objects::nonNull)
				.map(String::trim).filter(s -> !s.isEmpty()).collect(Collectors.toList());

		List<SupplierClassification> out = new ArrayList<>();

		for (MatchResult r : unmatched) {
			try {
				String supplierName = defaultString(r.getSupplierName());
				if (supplierName.isBlank() && r.getEnrichmentData() != null) {
					supplierName = defaultString(r.getEnrichmentData().getSupplierName());
				}

				String titles = defaultString(r.getTitle());
				if (titles.isBlank() && r.getEnrichmentData() != null) {
					titles = defaultString(r.getEnrichmentData().getTitles());
				}

				String snippets = defaultString(r.getSnippet());
				if (snippets.isBlank() && r.getEnrichmentData() != null) {
					snippets = defaultString(r.getEnrichmentData().getSnippets());
				}

				String originalUrl = r.getOriginalUrl();
				if (originalUrl == null && r.getEnrichmentData() != null) {
					originalUrl = r.getEnrichmentData().getUrls();
				}

				String firstUrl = r.getFirstUrl();
				if (firstUrl == null && r.getEnrichmentData() != null) {
					firstUrl = r.getEnrichmentData().getFirstUrl();
				}

				String googleContext = rankGoogleResults(supplierName, titles, snippets);

				Instant start = Instant.now();
				String gptRaw = tryClassifyWithRetries(supplierName, googleContext, 3);
				double responseTimeSec = Duration.between(start, Instant.now()).toMillis() / 1000.0;

				GptParsed parsed = parseGptClassification(gptRaw);

				String normalized = normalizeClassification(parsed.classification);

				TaxonomyMatch tm = matchTaxonomyOrSuggest(normalized, taxonomyList, subcategories,
						parsed.classification);

				SupplierClassification sc = new SupplierClassification();
				sc.setBatchId(batchId);
				sc.setSupplierName(supplierName);
				sc.setSupplierMaster(supplierName == null ? null : supplierName.toUpperCase());
				sc.setTitles(titles);
				sc.setSnippets(snippets);
				sc.setSupplierClassification(parsed.classification); // original GPT classification
				sc.setBriefDescription(parsed.briefDescription);
				sc.setFullAiResponse(gptRaw);
				sc.setOfferings(parsed.offerings);
				sc.setResponseTime(BigDecimal.valueOf(round(responseTimeSec, 2)));
				sc.setUrls(originalUrl);
				sc.setFirstUrl(firstUrl);
				sc.setCategory(tm.category);
				sc.setSubcategory(tm.subCategory);
				sc.setMatchConfidence(tm.confidenceLevel);
				sc.setConfidenceScore(BigDecimal.valueOf(confidenceScores.getOrDefault(tm.confidenceLevel, 0.50)));
				sc.setClass1(tm.category);
				sc.setClass2(parsed.classification);

				out.add(sc);

			} catch (Exception ex) {
				log.error("Failed to classify supplier {} : {}", r.getSupplierName(), ex.getMessage(), ex);
			}
		}

		if (!out.isEmpty()) {
			supplierClassificationRepo.saveAll(out);
			log.info("Step 3 complete: {} rows saved into supplier_classification", out.size());
		} else {
			log.info("Step 3 complete: no rows to save");
		}
	}

	private String defaultString(String s) {
		return s == null ? "" : s;
	}

	private static double round(double v, int places) {
		double factor = Math.pow(10, places);
		return Math.round(v * factor) / factor;
	}

	private String tryClassifyWithRetries(String supplierName, String googleContext, int maxAttempts) {
		String prompt = buildClassificationPrompt(supplierName, googleContext);

		for (int attempt = 1; attempt <= maxAttempts; attempt++) {
			try {
				return openAiService.classifyRaw(prompt);
			} catch (Exception e) {
				log.warn("OpenAI classify attempt {} failed for {}: {}", attempt, supplierName, e.getMessage());
				try {
					Thread.sleep(1000L * attempt);
				} catch (InterruptedException ignored) {
				}
			}
		}
		return "";
	}

	private String buildClassificationPrompt(String supplierName, String googleContext) {
		return """
				You are an AI expert in business classification.

				TASK 1: Return a business classification in EXACTLY 2 to 3 words, ending with the word "Supplier". No leading descriptors or vague terms.
				TASK 2: Identify up to 5 real-world products/services (max 2 words each).
				TASK 3: Write a one-sentence summary of what this supplier does. Be specific, and avoid vague or filler phrases.

				STRICT FORMAT:
				[Classification] | [Brief description.]
				Key Offerings: [Item1, Item2, Item3, Item4, Item5]
				Note: [Explanation]

				Supplier: %s
				Google Search Results:
				%s
				"""
				.formatted(supplierName, googleContext);
	}

	/**
	 * Parse GPT output and also clean: - [Classification] -> Classification - Key
	 * Offerings: [] -> "" (empty)
	 */
	private GptParsed parseGptClassification(String text) {
		if (text == null)
			text = "";
		text = text.replaceAll("```", "").trim();

		String[] lines = text.split("\\r?\\n");
		String first = lines.length > 0 ? lines[0].trim() : "";

		String classification = "";
		String brief = "";
		String offerings = "";

		Pattern p = Pattern.compile("^(.*?)\\|\\s*(.*)$");
		Matcher m = p.matcher(first);
		if (m.find()) {
			classification = cleanBrackets(m.group(1).trim());
			brief = m.group(2).trim();
		} else {
			classification = cleanBrackets(first);
			brief = "";
		}

		for (String l : lines) {
			if (l.toLowerCase().startsWith("key offerings:")) {
				offerings = cleanOfferings(l.substring("key offerings:".length()).trim());
				break;
			}
		}
		return new GptParsed(classification, brief, offerings);
	}

	/**
	 * Remove simple wrapping brackets: "[Industrial Supplier]" -> "Industrial
	 * Supplier"
	 */
	private String cleanBrackets(String s) {
		if (s == null)
			return "";
		s = s.trim();
		if (s.startsWith("[") && s.endsWith("]") && s.length() > 2) {
			s = s.substring(1, s.length() - 1).trim();
		}
		return s;
	}

	/**
	 * Clean offerings: "[]", "[A, B]" etc. -> "A, B" or "".
	 */
	private String cleanOfferings(String s) {
		if (s == null)
			return "";
		s = s.trim();
		if (s.startsWith("[") && s.endsWith("]")) {
			s = s.substring(1, s.length() - 1).trim();
		}
		if (s.equals("") || s.equals("[]")) {
			return "";
		}
		return s;
	}

	private String normalizeClassification(String raw) {
		if (raw == null || raw.isBlank())
			return "General Supplier";

		// Clean off GPT brackets first, then normalize
		String s = cleanBrackets(raw).replace("&", " ").trim();
		List<String> words = new ArrayList<>(Arrays.asList(s.split("\\s+")));

		Set<String> pythonKeep = Set.of("retail", "services", "e-commerce", "technology", "logistics");

		if (!words.isEmpty() && REMOVE_LEADING.contains(words.get(0).toLowerCase())
				&& !pythonKeep.contains(words.get(0).toLowerCase())) {
			words.remove(0);
		}

		List<String> filtered = words.stream()
				.filter(w -> !REMOVE_ANY.contains(w.toLowerCase()) || pythonKeep.contains(w.toLowerCase()))
				.collect(Collectors.toList());

		boolean hasSupplier = filtered.stream().anyMatch(w -> w.equalsIgnoreCase("Supplier"));
		if (!hasSupplier) {
			filtered.add("Supplier");
		}

		if (filtered.size() > 4) { // 3 words + Supplier
			filtered = new ArrayList<>(filtered.subList(0, 3));
			filtered.add("Supplier");
		}

		return String.join(" ", filtered).trim();
	}

	/**
	 * Matching logic: exact -> fuzzy (jw>=0.90 & shared keywords) -> GPT fallback.
	 * Additionally, promote very strong fuzzy matches (jw>=0.98) to "Exact"
	 * confidence.
	 */
	private TaxonomyMatch matchTaxonomyOrSuggest(String classification, List<Taxonomy> taxonomyList,
			List<String> subcategories, String originalAiClassification) {
		if (classification == null || classification.isBlank())
			classification = "Unmatched";

		String normalized = normalizeClassification(classification);

		// 1. Exact match (case-insensitive)
		for (Taxonomy t : taxonomyList) {
			if (t.getSubCategory() != null && t.getSubCategory().equalsIgnoreCase(normalized)) {
				return new TaxonomyMatch(t.getCategory(), t.getSubCategory(), "Exact");
			}
		}

		// 2. Fuzzy match with Jaro-Winkler similarity and shared keyword count
		Taxonomy bestFuzzy = null;
		double bestScore = 0.0;
		for (Taxonomy t : taxonomyList) {
			if (t.getSubCategory() == null)
				continue;
			String sub = t.getSubCategory().toLowerCase();
			String cls = normalized.toLowerCase();
			double sim = jw.apply(cls, sub);
			int shared = sharedKeywordCount(cls, sub);

			// similarity >= 0.90 AND at least 1 shared keyword
			if (sim >= 0.90 && shared >= 1 && sim > bestScore) {
				bestFuzzy = t;
				bestScore = sim;
			}
		}

		if (bestFuzzy != null) {
			// Promote ultra-strong fuzzy matches to "Exact"
			String level = bestScore >= 0.98 ? "Exact" : "Fuzzy";
			return new TaxonomyMatch(bestFuzzy.getCategory(), bestFuzzy.getSubCategory(), level);
		}

		// 3. GPT fallback
		try {
			OpenAIClassificationService.SuggestedCategory suggestion = openAiService
					.suggestCategoryFromList(originalAiClassification, taxonomyList);

			String suggested = suggestion.getSuggested();
			if (suggested != null && !suggested.isBlank()) {
				// Prefer exact match of suggested
				Optional<Taxonomy> exact = taxonomyList.stream()
						.filter(t -> t.getSubCategory() != null && t.getSubCategory().equalsIgnoreCase(suggested))
						.findFirst();
				if (exact.isPresent()) {
					return new TaxonomyMatch(exact.get().getCategory(), exact.get().getSubCategory(),
							"GPT-Suggested from List");
				}

				// Fallback fuzzy for suggested
				String fuzzy = findClosest(subcategories, suggested, 0.90);
				if (fuzzy != null) {
					Taxonomy t = taxonomyList.stream()
							.filter(x -> x.getSubCategory() != null && x.getSubCategory().equalsIgnoreCase(fuzzy))
							.findFirst().orElse(null);
					if (t != null) {
						return new TaxonomyMatch(t.getCategory(), t.getSubCategory(),
								"GPT-Suggested from List (Fuzzy)");
					}
				}

				// If still unmatched, return suggestion directly
				return new TaxonomyMatch(suggested, normalized, "Suggested by GPT (Unlisted)");
			}
		} catch (Exception ex) {
			log.warn("GPT fallback failed: {}", ex.getMessage());
		}

		return new TaxonomyMatch("Unmatched", "Unmatched", "Unmatched");
	}

	// count shared keywords between two strings
	private int sharedKeywordCount(String a, String b) {
		Set<String> aw = new HashSet<>(Arrays.asList(a.split("\\s+")));
		Set<String> bw = new HashSet<>(Arrays.asList(b.split("\\s+")));
		aw.retainAll(bw);
		return aw.size();
	}

	private String findClosest(List<String> candidates, String target, double cutoff) {
		if (target == null || target.isBlank())
			return null;
		double best = 0.0;
		String bestStr = null;
		for (String c : candidates) {
			if (c == null)
				continue;
			double sim = jw.apply(target.toLowerCase(), c.toLowerCase());
			if (sim > best && sim >= cutoff) {
				best = sim;
				bestStr = c;
			}
		}
		return bestStr;
	}

	private String rankGoogleResults(String name, String titles, String snippets) {
		String[] tList = titles.split("\\r?\\n");
		String[] sList = snippets.split("\\r?\\n");

		Set<String> businessKeywords = Set.of("manufacturer", "distributor", "logistics", "repair", "construction",
				"engineering", "wholesale", "retail", "solutions", "supply", "equipment", "services", "consulting",
				"products", "provider", "parts", "technology", "installation", "support");

		List<RankedResult> ranked = new ArrayList<>();
		for (int i = 0; i < Math.min(tList.length, sList.length); i++) {
			String title = tList[i].trim();
			String snippet = sList[i].trim();
			String combined = (title + " " + snippet).toLowerCase();
			int score = 0;
			if (!name.isBlank() && combined.contains(name.toLowerCase()))
				score += 3;
			for (String kw : businessKeywords)
				if (combined.contains(kw))
					score++;
			score += Math.max(0, 5 - i);
			ranked.add(new RankedResult(score, title, snippet));
		}

		ranked.sort((a, b) -> Integer.compare(b.score, a.score));
		return ranked.stream().limit(3).map(rr -> rr.title + " — " + rr.snippet).collect(Collectors.joining("\n"));
	}

	@Data
	@AllArgsConstructor
	private static class RankedResult {
		int score;
		String title;
		String snippet;
	}

	@Data
	private static class GptParsed {
		final String classification;
		final String briefDescription;
		final String offerings;
	}

	@Data
	private static class TaxonomyMatch {
		final String category;
		final String subCategory;
		final String confidenceLevel;
	}
}
