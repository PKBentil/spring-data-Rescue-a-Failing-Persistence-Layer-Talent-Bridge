package com.talent.bridge.service;
import com.talent.bridge.dto.ImportRow;
import com.talent.bridge.exception.ImportException;
import com.talent.bridge.model.Application;
import com.talent.bridge.model.ImportAudit;
import com.talent.bridge.model.Candidate;
import com.talent.bridge.repository.ApplicationRepository;
import com.talent.bridge.repository.ImportAuditRepository;
import com.talent.bridge.repository.CandidateRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

@Service
public class ImportService {

    private final CandidateRepository candidates;
    private final ApplicationRepository applications;
    private final ImportAuditRepository audits;

    public ImportService(CandidateRepository candidates, ApplicationRepository applications, ImportAuditRepository audits) {
        this.candidates = candidates;
        this.applications = applications;
        this.audits = audits;
    }

    // Import a batch of applications. We must always have an audit record of every attempt,
    // even one that fails.
    @Transactional
    public void importBatch(String batchRef, List<ImportRow> rows) throws ImportException {
        audits.save(new ImportAudit(batchRef, rows.size(), "STARTED", LocalDateTime.now()));

        for (ImportRow r : rows) {
            if (applications.existsByJobRef(r.jobRef())) {
                throw new ImportException("Row " + r.jobRef() + " has already been imported");
            }
            Candidate p = candidates.findById(r.candidateId())
                    .orElseThrow(() -> new IllegalArgumentException("No candidate " + r.candidateId()));
            Application c = new Application(r.score(), r.jobRef(), LocalDate.now());
            p.addApplication(c);
            applications.save(c);
        }
    }
}
