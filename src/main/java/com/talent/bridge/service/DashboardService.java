package com.talent.bridge.service;
import com.talent.bridge.repository.CandidateRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class DashboardService {

    private final CandidateRepository candidates;

    public DashboardService(CandidateRepository candidates) { this.candidates = candidates; }

    // One line per candidate with the count and total of their applications.
    // The database does the counting in a single query, however many candidates there are.
    // The dashboard reads this on every refresh; the figures only change when an import runs.
    @Transactional(readOnly = true)
    public List<String> summary() {
        return candidates.findDashboardRows().stream()
                .map(r -> r.name() + ": " + r.applicationCount() + " applications, total " + r.totalScore())
                .toList();
    }
}
