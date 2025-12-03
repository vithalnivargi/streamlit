package com.acceleratedinsight.supplierclassification.util;

import java.util.*;
import java.util.stream.Collectors;

import com.acceleratedinsight.supplierclassification.entity.ReferenceSupplier;

/**
 * TF-IDF + cosine matcher approximating: TfidfVectorizer(analyzer='char_wb',
 * ngram_range=(3,5)) + NearestNeighbors(metric='cosine', n_neighbors=1)
 */
public class TfIdfNameMatcher {

	public static class Match {
		private final ReferenceSupplier supplier;
		private final double similarity;

		public Match(ReferenceSupplier supplier, double similarity) {
			this.supplier = supplier;
			this.similarity = similarity;
		}

		public ReferenceSupplier getSupplier() {
			return supplier;
		}

		public double getSimilarity() {
			return similarity;
		}
	}

	private final List<ReferenceSupplier> refSuppliers;
	private final List<Map<String, Double>> docVectors = new ArrayList<>();
	private final List<Double> docNorms = new ArrayList<>();
	private final Map<String, Double> idfMap = new HashMap<>();

	public TfIdfNameMatcher(List<String> names, List<ReferenceSupplier> suppliers) {
		this.refSuppliers = suppliers;
		build(names);
	}

	private void build(List<String> names) {
		int nDocs = names.size();
		List<List<String>> tokenLists = names.stream().map(this::tokenize).collect(Collectors.toList());

		// DF
		Map<String, Integer> df = new HashMap<>();
		for (List<String> toks : tokenLists) {
			Set<String> unique = new HashSet<>(toks);
			for (String t : unique) {
				df.merge(t, 1, Integer::sum);
			}
		}

		// IDF ~ scikit: log((1 + n_docs) / (1 + df)) + 1
		for (Map.Entry<String, Integer> e : df.entrySet()) {
			String term = e.getKey();
			int c = e.getValue();
			double idf = Math.log((1.0 + nDocs) / (1.0 + c)) + 1.0;
			idfMap.put(term, idf);
		}

		// Build TF-IDF vectors (raw freq * idf, then L2 normalize)
		for (List<String> toks : tokenLists) {
			Map<String, Double> tfidf = new HashMap<>();
			if (toks.isEmpty()) {
				docVectors.add(tfidf);
				docNorms.add(1.0);
				continue;
			}

			Map<String, Long> tf = toks.stream().collect(Collectors.groupingBy(t -> t, Collectors.counting()));

			double normSq = 0.0;
			for (Map.Entry<String, Long> e : tf.entrySet()) {
				String term = e.getKey();
				double freq = e.getValue();
				double idf = idfMap.getOrDefault(term, 0.0);
				double w = freq * idf;
				tfidf.put(term, w);
				normSq += w * w;
			}
			double norm = normSq == 0.0 ? 1.0 : Math.sqrt(normSq);
			docVectors.add(tfidf);
			docNorms.add(norm);
		}
	}

	/**
	 * char_wb 3–5 n-grams with padding.
	 */
	private List<String> tokenize(String s) {
		if (s == null) {
			return List.of();
		}
		String normalized = s.toLowerCase().replaceAll("\\s+", " ").trim();
		if (normalized.isEmpty()) {
			return List.of();
		}

		String padded = " " + normalized + " ";
		List<String> grams = new ArrayList<>();
		int minN = 3;
		int maxN = 5;

		for (int n = minN; n <= maxN; n++) {
			if (padded.length() < n) {
				continue;
			}
			for (int i = 0; i <= padded.length() - n; i++) {
				grams.add(padded.substring(i, i + n));
			}
		}
		return grams;
	}

	private static double cosine(Map<String, Double> q, double qn, Map<String, Double> d, double dn) {
		if (q.isEmpty() || d.isEmpty() || qn == 0.0 || dn == 0.0) {
			return 0.0;
		}
		double dot = 0.0;
		for (Map.Entry<String, Double> e : q.entrySet()) {
			Double v = d.get(e.getKey());
			if (v != null) {
				dot += e.getValue() * v;
			}
		}
		return dot / (qn * dn);
	}

	public Match findBestMatch(String qName) {
		Map<String, Double> qVec = buildQuery(qName);
		if (qVec.isEmpty()) {
			return null;
		}
		double qNorm = Math.sqrt(qVec.values().stream().mapToDouble(v -> v * v).sum());
		if (qNorm == 0.0) {
			return null;
		}

		double best = 0.0;
		int bestIdx = -1;
		for (int i = 0; i < docVectors.size(); i++) {
			double sim = cosine(qVec, qNorm, docVectors.get(i), docNorms.get(i));
			if (sim > best) {
				best = sim;
				bestIdx = i;
			}
		}
		return bestIdx < 0 ? null : new Match(refSuppliers.get(bestIdx), best);
	}

	private Map<String, Double> buildQuery(String q) {
		List<String> toks = tokenize(q);
		Map<String, Double> tfidf = new HashMap<>();
		if (toks.isEmpty()) {
			return tfidf;
		}

		Map<String, Long> tf = toks.stream().collect(Collectors.groupingBy(t -> t, Collectors.counting()));
		for (Map.Entry<String, Long> e : tf.entrySet()) {
			String term = e.getKey();
			double freq = e.getValue();
			double idf = idfMap.getOrDefault(term, 0.0);
			tfidf.put(term, freq * idf);
		}
		return tfidf;
	}
}
