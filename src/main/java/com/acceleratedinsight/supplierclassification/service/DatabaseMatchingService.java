package com.acceleratedinsight.supplierclassification.service;

import java.util.*;
import java.util.stream.Collectors;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.acceleratedinsight.supplierclassification.dto.DatabaseMatchingResult;
import com.acceleratedinsight.supplierclassification.entity.EnrichedRefProfile;
import com.acceleratedinsight.supplierclassification.entity.EnrichmentData;
import com.acceleratedinsight.supplierclassification.entity.MatchResult;
import com.acceleratedinsight.supplierclassification.entity.ProcessingBatch;
import com.acceleratedinsight.supplierclassification.entity.ReferenceSupplier;
import com.acceleratedinsight.supplierclassification.entity.ReferenceSupplierProfile;
import com.acceleratedinsight.supplierclassification.repository.EnrichedRefProfileRepository;
import com.acceleratedinsight.supplierclassification.repository.EnrichmentDataRepository;
import com.acceleratedinsight.supplierclassification.repository.MatchResultRepository;
import com.acceleratedinsight.supplierclassification.repository.ProcessingBatchRepository;
import com.acceleratedinsight.supplierclassification.repository.ReferenceSupplierProfileRepository;
import com.acceleratedinsight.supplierclassification.repository.ReferenceSupplierRepository;
import com.acceleratedinsight.supplierclassification.util.FuzzyUtil;
import com.acceleratedinsight.supplierclassification.util.TextUtil;
import com.acceleratedinsight.supplierclassification.util.TfIdfNameMatcher;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

@Service
@RequiredArgsConstructor
@Slf4j
public class DatabaseMatchingService {

	private final EnrichmentDataRepository enrichmentDataRepository;
	private final ReferenceSupplierRepository referenceSupplierRepository;
	private final ReferenceSupplierProfileRepository referenceSupplierProfileRepository;
	private final MatchResultRepository matchResultRepository;
	private final EnrichedRefProfileRepository enrichedRefProfileRepository;
	private final BlockedDomainService blockedDomainService;
	private final ProcessingBatchRepository processingBatchRepository;

	@Transactional
	public DatabaseMatchingResult runDatabaseMatching(String batchId) {

		log.info("Database Matching started for batch {}", batchId);

		List<EnrichmentData> enrichments = enrichmentDataRepository.findByBatchId(batchId);
		if (enrichments.isEmpty()) {
			log.warn("No enrichment data found for batch {}", batchId);
			return DatabaseMatchingResult.builder().batchId(batchId).totalRecords(0).matchedRecords(0).noMatchRecords(0)
					.enrichedProfiles(0).build();
		}

		List<ReferenceSupplier> refSuppliers = referenceSupplierRepository.findAll();
		if (refSuppliers.isEmpty()) {
			log.warn("No reference suppliers found – cannot match for batch {}", batchId);
			return DatabaseMatchingResult.builder().batchId(batchId).totalRecords(enrichments.size()).matchedRecords(0)
					.noMatchRecords(enrichments.size()).enrichedProfiles(0).build();
		}

		Set<String> blocked = blockedDomainService.getActiveBlockedDomains().stream().map(String::toLowerCase)
				.map(TextUtil::extractCleanDomain).filter(s -> !s.isBlank()).collect(Collectors.toSet());

		Map<String, ReferenceSupplier> paByUrl = new LinkedHashMap<>();
		Map<String, ReferenceSupplier> paByName = new LinkedHashMap<>();

		refSuppliers.stream().sorted(Comparator.comparing(ReferenceSupplier::getRef)).forEach(pa -> {
			String normUrl = TextUtil.normalizeFast(pa.getFirstUrl());
			String normName = TextUtil.normalizeFast(pa.getSupplierMaster());

			if (!normUrl.isEmpty()) {
				paByUrl.putIfAbsent(normUrl, pa);
			}
			if (!normName.isEmpty()) {
				paByName.putIfAbsent(normName, pa);
			}
		});

		log.info("Reference suppliers loaded: {}, URL keys: {}, Name keys: {}", refSuppliers.size(), paByUrl.size(),
				paByName.size());

		List<MatchResult> results = new ArrayList<>();

		for (EnrichmentData ed : enrichments) {
			String supplierName = Optional.ofNullable(ed.getSupplierName()).orElse("");

			String firstUrl = Optional.ofNullable(ed.getFirstUrl()).orElse("");
			String normUrl = TextUtil.normalizeFast(firstUrl);
			String normName = TextUtil.normalizeFast(supplierName);
			String blockedUrl = TextUtil.isBlockedFast(firstUrl, blocked);

			MatchResult r = MatchResult.builder().batchId(batchId).enrichmentData(ed).supplierName(supplierName)
					.title(ed.getTitles()).snippet(ed.getSnippets()).originalUrl(ed.getUrls()).firstUrl(firstUrl)
					.blockedUrl(blockedUrl).matchStatus("No Match").similarityScore(0.0).nameSimilarityOnUrlMatch(0.0)
					.build();

			if (!normUrl.isEmpty()) {
				ReferenceSupplier hit = paByUrl.get(normUrl);
				if (hit != null) {
					r.setMatchedSupplierMaster(hit.getSupplierMaster());
					r.setMatchedFirstUrl(hit.getFirstUrl());
					r.setMatchedRef(hit.getRef());
					r.setMatchStatus("Matched by URL");
				}
			}

			if ("No Match".equals(r.getMatchStatus())) {
				ReferenceSupplier hit = paByName.get(normName);
				if (hit != null) {
					r.setMatchedSupplierMaster(hit.getSupplierMaster());
					r.setMatchedFirstUrl(hit.getFirstUrl());
					r.setMatchedRef(hit.getRef());
					r.setSimilarityScore(100.0);
					r.setMatchStatus("Matched by Name (Exact)");
				}
			}

			results.add(r);
		}

		Map<Long, String> refNameNorm = refSuppliers.stream().collect(Collectors.toMap(ReferenceSupplier::getRef,
				rs -> TextUtil.normalizeFast(rs.getSupplierMaster()), (a, b) -> a));

		for (MatchResult r : results) {
			if ("Matched by URL".equals(r.getMatchStatus()) && r.getMatchedRef() != null) {
				String left = TextUtil.normalizeFast(r.getSupplierName());
				System.out.println("left Name : " + left);
				String right = refNameNorm.getOrDefault(r.getMatchedRef(), "");
				System.out.println("right Name : " + right);
				double score = FuzzyUtil.tokenSortRatio(left, right);
				r.setNameSimilarityOnUrlMatch(score);

			}
		}

		double hardThr = 0.87;
		double softThr = 0.85;

		List<MatchResult> stillNoMatch = results.stream().filter(r -> "No Match".equals(r.getMatchStatus()))
				.collect(Collectors.toList());

		if (!stillNoMatch.isEmpty()) {
			List<String> refNamesNorm = refSuppliers.stream().map(x -> TextUtil.normalizeFast(x.getSupplierMaster()))
					.collect(Collectors.toList());

			TfIdfNameMatcher matcher = new TfIdfNameMatcher(refNamesNorm, refSuppliers);

			for (MatchResult r : stillNoMatch) {
				String q = TextUtil.normalizeFast(r.getSupplierName());
				if (q.isEmpty()) {
					continue;
				}

				TfIdfNameMatcher.Match best = matcher.findBestMatch(q);
				if (best == null) {
					continue;
				}

				double sim = best.getSimilarity();
				if (sim >= softThr) {
					ReferenceSupplier hit = best.getSupplier();
					r.setMatchedSupplierMaster(hit.getSupplierMaster());
					r.setMatchedFirstUrl(hit.getFirstUrl());
					r.setMatchedRef(hit.getRef());
					r.setSimilarityScore(Math.round(sim * 100.0 * 100.0) / 100.0);
					r.setMatchStatus(sim >= hardThr ? "Matched by Name Similarity" : "Matched by Name (Soft)");
				}
			}
		}

		for (MatchResult r : results) {
			Double s = r.getNameSimilarityOnUrlMatch();
			System.out.println("Name similarit on url match : " + s);
			if ("Matched by URL".equals(r.getMatchStatus()) && (s == null || s < 50)) {
				r.setMatchStatus("No Match");
				r.setMatchedRef(0L);
				r.setMatchedSupplierMaster(null);
				r.setMatchedFirstUrl(null);
				r.setSimilarityScore(0.0);
			}
		}

		matchResultRepository.saveAll(results);

		long total = results.size();
		long matched = results.stream().filter(r -> !"No Match".equals(r.getMatchStatus())).count();
		long noMatch = total - matched;

		log.info("Saved {} match_result rows for batch {} (matched={}, noMatch={})", total, batchId, matched, noMatch);

		List<MatchResult> good = results.stream().filter(r -> !"No Match".equals(r.getMatchStatus()))
				.filter(r -> r.getMatchedRef() != null && r.getMatchedRef() > 0).collect(Collectors.toList());

		Set<Long> refs = good.stream().map(MatchResult::getMatchedRef).collect(Collectors.toSet());

		Map<Long, ReferenceSupplierProfile> profileMap = referenceSupplierProfileRepository.findByRefIn(refs).stream()
				.collect(Collectors.toMap(ReferenceSupplierProfile::getRef, p -> p, (a, b) -> a));

		List<EnrichedRefProfile> enriched = new ArrayList<>();

		for (MatchResult r : good) {
			ReferenceSupplierProfile p = profileMap.get(r.getMatchedRef());
			if (p == null) {
				log.warn("No ReferenceSupplierProfile found for ref {} (batch {})", r.getMatchedRef(), batchId);
				continue;
			}

			String l1 = Optional.ofNullable(p.getLevel1()).orElse("").trim();
			String l2 = Optional.ofNullable(p.getLevel2()).orElse("").trim();

			EnrichedRefProfile e = EnrichedRefProfile.builder().batchId(batchId).supplierName(r.getSupplierName())
					.title(r.getTitle()).snippet(r.getSnippet()).originalUrl(r.getOriginalUrl())
					.firstUrl(r.getFirstUrl()).matchedSupplierMaster(r.getMatchedSupplierMaster())
					.matchedFirstUrl(r.getMatchedFirstUrl()).matchedRef(r.getMatchedRef())
					.similarityScore(r.getSimilarityScore()).matchStatus(r.getMatchStatus())
					.blockedUrl(r.getBlockedUrl()).nameSimilarityOnUrlMatch(r.getNameSimilarityOnUrlMatch())
					.inputSupplierName(r.getSupplierName()).supplierNameProfile(p.getSupplierName())
					.supplierMaster(p.getSupplierMaster()).briefDescription(p.getBriefDescription())
					.offerings(p.getOfferings()).level1(l1).level2(l2).ref(p.getRef()).category(l1).subcategory(l2)
					.supplierClassification(l2).build();

			enriched.add(e);
		}

		enrichedRefProfileRepository.saveAll(enriched);
		log.info("Saved {} enriched_ref_profile rows for batch {}", enriched.size(), batchId);

		processingBatchRepository.findByBatchId(batchId).ifPresent(batch -> {
			batch.setStatus(ProcessingBatch.BatchStatus.MATCHED);
			batch.setStep2Completed(true);
			processingBatchRepository.save(batch);
		});

		log.info("Database Matching complete for batch {}", batchId);

		return DatabaseMatchingResult.builder().batchId(batchId).totalRecords(total).matchedRecords(matched)
				.noMatchRecords(noMatch).enrichedProfiles(enriched.size()).build();
	}
}
