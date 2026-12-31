package com.talent.bridge.service;
import com.talent.bridge.model.ImportAudit;
import com.talent.bridge.repository.ImportAuditRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;

// Writes audit records in transactions of their own, so a failed import cannot undo them.
@Service
public class ImportAuditService {

    private final ImportAuditRepository audits;

    public ImportAuditService(ImportAuditRepository audits) { this.audits = audits; }

    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public Long recordStarted(String batchRef, String importedBy, int rowCount) {
        return audits.save(new ImportAudit(batchRef, importedBy, rowCount, LocalDateTime.now())).getId();
    }

    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void recordFailed(Long auditId, String reason) {
        audits.findById(auditId).orElseThrow().markFailed(reason, LocalDateTime.now());
    }
}
