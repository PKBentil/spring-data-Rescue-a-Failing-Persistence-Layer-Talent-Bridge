package com.talent.bridge.controller;
import com.talent.bridge.dto.CandidateView;
import com.talent.bridge.repository.CandidateRepository;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/candidates")
public class CandidateController {

    private final CandidateRepository candidates;

    public CandidateController(CandidateRepository candidates) { this.candidates = candidates; }

    // Lists every candidate, all at once.
    @GetMapping
    public List<CandidateView> list() {
        return candidates.findAll().stream()
                .map(p -> new CandidateView(p.getId(), p.getName(), p.getApplications().size()))
                .toList();
    }
}
