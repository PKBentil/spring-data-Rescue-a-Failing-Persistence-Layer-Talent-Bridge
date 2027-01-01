package com.talent.bridge.service;
import com.talent.bridge.model.Candidate;
import com.talent.bridge.repository.CandidateRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class SearchService {

    private final CandidateRepository candidates;

    public SearchService(CandidateRepository candidates) { this.candidates = candidates; }

    // Find candidates whose name contains the given text.
    @Transactional(readOnly = true)
    public List<Candidate> searchByName(String q) {
        return candidates.findByNameContainingOrderById(q);
    }
}
