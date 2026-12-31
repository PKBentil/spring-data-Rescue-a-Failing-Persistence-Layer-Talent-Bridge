package com.talent.bridge.model;
import jakarta.persistence.*;
import java.time.LocalDate;

@Entity
@Table(name = "applications",
        // The database refuses a repeated job reference even if two imports run at the same moment.
        uniqueConstraints = @UniqueConstraint(name = "uk_applications_job_ref", columnNames = "job_ref"),
        // Not every database indexes foreign keys by itself (PostgreSQL does not), and the dashboard joins on this one.
        indexes = @Index(name = "ix_applications_candidate", columnList = "candidate_id"))
public class Application {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "candidate_id")
    private Candidate candidate;

    private double score;
    private String jobRef;
    private LocalDate date;

    // The import that created this application, which says who imported it and when. Null if it was not imported.
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "import_audit_id")
    private ImportAudit importAudit;

    protected Application() {}
    public Application(double score, String jobRef, LocalDate date) { this.score = score; this.jobRef = jobRef; this.date = date; }
    public Application(double score, String jobRef, LocalDate date, ImportAudit importAudit) { this(score, jobRef, date); this.importAudit = importAudit; }

    public Long getId() { return id; }
    public Candidate getCandidate() { return candidate; }
    public void setCandidate(Candidate p) { this.candidate = p; }
    public double getScore() { return score; }
    public String getJobRef() { return jobRef; }
    public LocalDate getDate() { return date; }
    public ImportAudit getImportAudit() { return importAudit; }
}
