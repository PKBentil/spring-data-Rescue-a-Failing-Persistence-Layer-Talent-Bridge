package com.talent.bridge.model;
import jakarta.persistence.*;
import java.util.ArrayList;
import java.util.List;

@Entity
public class Candidate {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    private String name;
    private String email;

    // Free-form notes staff type in. No fixed structure.
    @Column(length = 2000)
    private String notes;

    @OneToMany(mappedBy = "candidate", fetch = FetchType.LAZY)
    private List<Application> applications = new ArrayList<>();

    protected Candidate() {}
    public Candidate(String name, String email, String notes) { this.name = name; this.email = email; this.notes = notes; }

    public Long getId() { return id; }
    public String getName() { return name; }
    public String getEmail() { return email; }
    public String getNotes() { return notes; }
    public List<Application> getApplications() { return applications; }
    public void addApplication(Application c) { applications.add(c); c.setCandidate(this); }
}
