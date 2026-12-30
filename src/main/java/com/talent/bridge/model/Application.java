package com.talent.bridge.model;
import jakarta.persistence.*;
import java.time.LocalDate;

@Entity
@Table(name = "applications")
public class Application {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "candidate_id")
    private Candidate candidate;

    private double score;
    private String jobRef;
    private LocalDate date;

    protected Application() {}
    public Application(double score, String jobRef, LocalDate date) { this.score = score; this.jobRef = jobRef; this.date = date; }

    public Long getId() { return id; }
    public Candidate getCandidate() { return candidate; }
    public void setCandidate(Candidate p) { this.candidate = p; }
    public double getScore() { return score; }
    public String getJobRef() { return jobRef; }
    public LocalDate getDate() { return date; }
}
