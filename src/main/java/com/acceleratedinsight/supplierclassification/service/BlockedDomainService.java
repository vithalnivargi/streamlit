package com.acceleratedinsight.supplierclassification.service;

import java.time.LocalDateTime;
import java.util.Collections;
import java.util.List;

import org.springframework.stereotype.Service;

import com.acceleratedinsight.supplierclassification.repository.BlockedDomainRepository;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class BlockedDomainService {

	private final BlockedDomainRepository blockedDomainRepository;

	private List<String> cachedDomains = Collections.emptyList();
	private LocalDateTime lastLoaded = LocalDateTime.MIN;

	public List<String> getActiveBlockedDomains() {
		if (cachedDomains.isEmpty() || lastLoaded.plusMinutes(5).isBefore(LocalDateTime.now())) {
			cachedDomains = blockedDomainRepository.findAllActiveDomains();
			cachedDomains = cachedDomains.stream().filter(d -> d != null && !d.isBlank()).map(String::toLowerCase)
					.toList();
			lastLoaded = LocalDateTime.now();
		}
		return cachedDomains;
	}

	public boolean isBlockedDomain(String domain) {
		if (domain == null || domain.isBlank())
			return false;
		String d = domain.toLowerCase();
		return getActiveBlockedDomains().contains(d);
	}
}
