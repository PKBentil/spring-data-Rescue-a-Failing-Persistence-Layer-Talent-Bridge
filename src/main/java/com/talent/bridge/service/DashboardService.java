package com.talent.bridge.service;
import com.talent.bridge.config.CacheConfig;
import com.talent.bridge.repository.CandidateRepository;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class DashboardService {

    static final String CACHE_KEY = "'summary'";

    private final CandidateRepository candidates;

    public DashboardService(CandidateRepository candidates) { this.candidates = candidates; }

    // One line per candidate with the count and total of their applications.
    // The database does the counting in a single query, however many candidates there are.
    // The dashboard reads this on every refresh; the figures only change when an import runs,
    // so they are cached and DashboardCacheEvictor clears them after each import.
    @Cacheable(cacheNames = CacheConfig.DASHBOARD, key = CACHE_KEY)
    @Transactional(readOnly = true)
    public List<String> summary() {
        return candidates.findDashboardRows().stream()
                .map(r -> r.name() + ": " + r.applicationCount() + " applications, total " + r.totalScore())
                .toList();
    }
}
