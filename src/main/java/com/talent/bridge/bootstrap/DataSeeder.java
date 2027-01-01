package com.talent.bridge.bootstrap;
import com.talent.bridge.event.DashboardFiguresChanged;
import com.talent.bridge.model.Application;
import com.talent.bridge.model.Candidate;
import com.talent.bridge.repository.ApplicationRepository;
import com.talent.bridge.repository.CandidateRepository;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;

// Seeds a staging-sized data set: 120 candidates with 4 applications each.
@Component
@org.springframework.core.annotation.Order(1)
public class DataSeeder implements CommandLineRunner {

    private static final String[] NAMES = {"Akosua M.", "Kwame O.", "Yaa B.", "Kofi A.", "Efua S.", "Nana K."};
    private static final String[] NOTES = {"Open to relocating to Kumasi; not to Takoradi.", "Strong Java, weak SQL; recheck after the course.", "Notice period three months; current employer counter-offers.", "Prefers hybrid; two office days at most.", "", "Referred by a placed candidate; mention the referral."};

    private final CandidateRepository candidates;
    private final ApplicationRepository applications;
    private final ApplicationEventPublisher events;

    public DataSeeder(CandidateRepository candidates, ApplicationRepository applications, ApplicationEventPublisher events) {
        this.candidates = candidates;
        this.applications = applications;
        this.events = events;
    }

    @Override
    @Transactional
    public void run(String... args) {
        if (candidates.count() > 0) return;
        for (int i = 0; i < 120; i++) {
            String name = NAMES[i % NAMES.length] + " " + (i / NAMES.length + 1);
            Candidate p = candidates.save(new Candidate(name, "candidate" + (i + 1) + "@example.com", NOTES[i % NOTES.length]));
            for (int j = 1; j <= 4; j++) {
                Application c = new Application(100.0 * j, "REF-" + (i + 1) + "-" + j, LocalDate.now().minusDays(j));
                p.addApplication(c);
                applications.save(c);
            }
        }
        events.publishEvent(new DashboardFiguresChanged());
    }
}
