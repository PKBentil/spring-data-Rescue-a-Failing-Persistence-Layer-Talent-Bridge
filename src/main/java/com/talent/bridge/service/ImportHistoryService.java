package com.talent.bridge.service;
import com.talent.bridge.dto.ImportHistoryView;
import com.talent.bridge.model.ImportAudit;
import com.talent.bridge.repository.ImportAuditRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Optional;

// Answers the board's questions from the audit trail: what was imported, by whom, when, and what went wrong.
@Service
@Transactional(readOnly = true)
public class ImportHistoryService {

    private final ImportAuditRepository audits;

    public ImportHistoryService(ImportAuditRepository audits) { this.audits = audits; }

    // Newest first. A null status means every attempt.
    public Page<ImportHistoryView> list(String status, int page, int size) {
        PageRequest request = PageRequest.of(page, size);
        Page<ImportAudit> found = status == null
                ? audits.findAllByOrderByIdDesc(request)
                : audits.findByStatusOrderByIdDesc(status, request);
        return found.map(ImportHistoryView::of);
    }

    // Empty if there is no such application, or if it did not come from an import.
    public Optional<ImportHistoryView> findImportOf(String jobRef) {
        return audits.findByApplicationJobRef(jobRef).map(ImportHistoryView::of);
    }
}
