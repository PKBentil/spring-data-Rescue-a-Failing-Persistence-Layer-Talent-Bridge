package com.talent.bridge.service;
import com.talent.bridge.dto.ImportRow;
import com.talent.bridge.event.DashboardFiguresChanged;
import com.talent.bridge.exception.ImportException;
import com.talent.bridge.model.Application;
import com.talent.bridge.model.Candidate;
import com.talent.bridge.model.ImportAudit;
import com.talent.bridge.repository.ApplicationRepository;
import com.talent.bridge.repository.CandidateRepository;
import com.talent.bridge.repository.ImportAuditRepository;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

// Saves one batch in one transaction: every row, or none.
// This is a separate bean from ImportService because @Transactional only applies to calls between beans.
@Service
public class ImportBatchWriter {

    private final CandidateRepository candidates;
    private final ApplicationRepository applications;
    private final ImportAuditRepository audits;
    private final ApplicationEventPublisher events;

    public ImportBatchWriter(CandidateRepository candidates, ApplicationRepository applications,
                             ImportAuditRepository audits, ApplicationEventPublisher events) {
        this.candidates = candidates;
        this.applications = applications;
        this.audits = audits;
        this.events = events;
    }

    // rollbackFor is needed because ImportException is checked, and Spring commits on checked exceptions by default.
    @Transactional(rollbackFor = Exception.class)
    public void write(Long auditId, List<ImportRow> rows) throws ImportException {
        ImportAudit audit = audits.findById(auditId).orElseThrow();

        for (ImportRow r : rows) {
            if (applications.existsByJobRef(r.jobRef())) {
                throw new ImportException("Row " + r.jobRef() + " has already been imported");
            }
            Candidate p = candidates.findById(r.candidateId())
                    .orElseThrow(() -> new IllegalArgumentException("No candidate " + r.candidateId()));
            Application c = new Application(r.score(), r.jobRef(), LocalDate.now(), audit);
            p.addApplication(c);
            applications.save(c);
        }

        // Commits together with the rows, so COMPLETED always means the rows are really there.
        audit.markCompleted(LocalDateTime.now());
        events.publishEvent(new DashboardFiguresChanged());
    }
}
