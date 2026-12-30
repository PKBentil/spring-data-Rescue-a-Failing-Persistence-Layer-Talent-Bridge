package com.talent.bridge.model;
import jakarta.persistence.*;
import java.time.LocalDateTime;

// The audit record of every import attempt.
@Entity
public class ImportAudit {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    private String batchRef;
    private int rowCount;
    private String status;
    private LocalDateTime at;

    protected ImportAudit() {}
    public ImportAudit(String batchRef, int rowCount, String status, LocalDateTime at) {
        this.batchRef = batchRef; this.rowCount = rowCount; this.status = status; this.at = at;
    }
    public Long getId() { return id; }
    public String getBatchRef() { return batchRef; }
    public String getStatus() { return status; }
}
