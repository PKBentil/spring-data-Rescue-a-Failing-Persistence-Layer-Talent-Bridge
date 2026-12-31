package com.talent.bridge.model;
import jakarta.persistence.*;
import java.time.LocalDateTime;

// The audit record of every import attempt: who ran it, when, and how it ended.
// A record left at STARTED means the application stopped mid-import; none of its rows were saved.
@Entity
public class ImportAudit {
    public static final String STARTED = "STARTED";
    public static final String COMPLETED = "COMPLETED";
    public static final String FAILED = "FAILED";

    private static final int MAX_REASON = 1000;

    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    private String batchRef;
    private String importedBy;
    private int rowCount;
    private String status;
    private LocalDateTime at;
    private LocalDateTime finishedAt;

    @Column(length = MAX_REASON)
    private String failureReason;

    protected ImportAudit() {}
    public ImportAudit(String batchRef, String importedBy, int rowCount, LocalDateTime at) {
        this.batchRef = batchRef; this.importedBy = importedBy; this.rowCount = rowCount; this.status = STARTED; this.at = at;
    }

    public void markCompleted(LocalDateTime when) { this.status = COMPLETED; this.finishedAt = when; }

    // The reason is cut to fit its column, so a long error message can never stop the failure being recorded.
    public void markFailed(String reason, LocalDateTime when) {
        this.status = FAILED;
        this.finishedAt = when;
        this.failureReason = reason != null && reason.length() > MAX_REASON ? reason.substring(0, MAX_REASON) : reason;
    }

    public Long getId() { return id; }
    public String getBatchRef() { return batchRef; }
    public String getImportedBy() { return importedBy; }
    public int getRowCount() { return rowCount; }
    public String getStatus() { return status; }
    public LocalDateTime getAt() { return at; }
    public LocalDateTime getFinishedAt() { return finishedAt; }
    public String getFailureReason() { return failureReason; }
}
