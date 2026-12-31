package com.talent.bridge.service;
import com.talent.bridge.dto.ImportRow;
import com.talent.bridge.exception.ImportException;
import org.springframework.stereotype.Service;

import java.util.List;

// Runs an import as three separate transactions: record the attempt, save the rows, record a failure.
// Deliberately not @Transactional: a transaction here would hold one connection while the audit
// waits for a second, which can exhaust the pool under load.
@Service
public class ImportService {

    private static final String UNKNOWN_IMPORTER = "unknown";

    private final ImportAuditService audit;
    private final ImportBatchWriter writer;

    public ImportService(ImportAuditService audit, ImportBatchWriter writer) {
        this.audit = audit;
        this.writer = writer;
    }

    public void importBatch(String batchRef, List<ImportRow> rows) throws ImportException {
        importBatch(batchRef, UNKNOWN_IMPORTER, rows);
    }

    // Import a batch of applications. We must always have an audit record of every attempt,
    // even one that fails.
    public void importBatch(String batchRef, String importedBy, List<ImportRow> rows) throws ImportException {
        Long auditId = audit.recordStarted(batchRef, importedBy, rows.size());
        try {
            writer.write(auditId, rows);
        } catch (ImportException | RuntimeException e) {
            recordFailure(auditId, e);
            throw e;
        }
    }

    // If recording the failure also fails, the caller still sees why the import failed.
    private void recordFailure(Long auditId, Exception cause) {
        try {
            audit.recordFailed(auditId, cause.getMessage());
        } catch (RuntimeException e) {
            cause.addSuppressed(e);
        }
    }
}
