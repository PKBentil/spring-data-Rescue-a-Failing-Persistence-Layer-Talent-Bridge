package com.talent.bridge.controller;
import com.talent.bridge.dto.CandidateView;
import com.talent.bridge.service.CandidateService;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import org.springframework.data.web.PagedModel;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/candidates")
public class CandidateController {

    private final CandidateService candidates;

    public CandidateController(CandidateService candidates) { this.candidates = candidates; }

    // Lists one page of candidates. The size limit stops a caller asking for the whole table.
    @GetMapping
    public PagedModel<CandidateView> list(
            @RequestParam(defaultValue = "0") @Min(0) @Max(1_000_000) int page,
            @RequestParam(defaultValue = "20") @Min(1) @Max(100) int size) {
        return new PagedModel<>(candidates.list(page, size));
    }
}
