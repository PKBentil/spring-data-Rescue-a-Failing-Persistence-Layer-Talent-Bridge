package com.talent.bridge.service;
import com.talent.bridge.model.Application;
import com.talent.bridge.model.Candidate;
import com.talent.bridge.repository.CandidateRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.List;

@Service
public class DashboardService {

    private final CandidateRepository candidates;

    public DashboardService(CandidateRepository candidates) { this.candidates = candidates; }

    // One line per candidate with the count and total of their applications.
    // The dashboard reads this on every refresh; the figures only change when an import runs.
    @Transactional(readOnly = true)
    public List<String> summary() {
        List<String> out = new ArrayList<>();
        for (Candidate p : candidates.findAll()) {
            double total = p.getApplications().stream().mapToDouble(Application::getScore).sum();
            out.add(p.getName() + ": " + p.getApplications().size() + " applications, total " + total);
        }
        return out;
    }
}
