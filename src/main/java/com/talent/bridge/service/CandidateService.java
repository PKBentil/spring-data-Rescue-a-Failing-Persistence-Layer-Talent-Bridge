package com.talent.bridge.service;
import com.talent.bridge.dto.CandidateView;
import com.talent.bridge.repository.CandidateRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class CandidateService {

    private final CandidateRepository candidates;

    public CandidateService(CandidateRepository candidates) { this.candidates = candidates; }

    @Transactional(readOnly = true)
    public Page<CandidateView> list(int page, int size) {
        return candidates.findPage(PageRequest.of(page, size));
    }
}
