package com.talent.bridge.dto;
import com.talent.bridge.model.ImportAudit;
import java.time.LocalDateTime;

// One import attempt as staff see it. rowsSaved is all of the batch or none of it, because imports never save part.
public record ImportHistoryView(Long id, String batchRef, String importedBy, LocalDateTime startedAt, LocalDateTime finishedAt,
                                String status, int rowsReceived, int rowsSaved, String failureReason) {

    public static ImportHistoryView of(ImportAudit i) {
        int saved = ImportAudit.COMPLETED.equals(i.getStatus()) ? i.getRowCount() : 0;
        return new ImportHistoryView(i.getId(), i.getBatchRef(), i.getImportedBy(), i.getAt(), i.getFinishedAt(),
                i.getStatus(), i.getRowCount(), saved, i.getFailureReason());
    }
}
