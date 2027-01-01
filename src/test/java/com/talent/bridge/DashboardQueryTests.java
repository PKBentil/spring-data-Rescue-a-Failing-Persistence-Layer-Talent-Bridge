package com.talent.bridge;
import com.talent.bridge.model.Application;
import com.talent.bridge.model.Candidate;
import com.talent.bridge.repository.ApplicationRepository;
import com.talent.bridge.repository.CandidateRepository;
import com.talent.bridge.service.DashboardService;
import jakarta.persistence.EntityManagerFactory;
import org.hibernate.SessionFactory;
import org.hibernate.stat.Statistics;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.cache.CacheManager;

import java.time.LocalDate;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest
class DashboardQueryTests {

    @Autowired DashboardService dashboard;
    @Autowired CandidateRepository candidates;
    @Autowired ApplicationRepository applications;
    @Autowired EntityManagerFactory emf;
    @Autowired CacheManager cacheManager;

    // These tests are about the query, so each refresh starts with nothing cached.
    @BeforeEach
    void emptyCache() { cacheManager.getCache("dashboard").clear(); }

    @Test
    void oneQueryHoweverManyCandidatesThereAre() {
        assertThat(statementsForOneRefresh()).isEqualTo(1);

        for (int i = 0; i < 50; i++) candidates.save(new Candidate("Extra " + i, "extra@example.com", ""));

        assertThat(statementsForOneRefresh()).isEqualTo(1);
    }

    @Test
    void figuresAreCorrectIncludingCandidatesWithNoApplications() {
        Candidate busy = candidates.save(new Candidate("Dashboard Busy", "busy@example.com", ""));
        saveApplication(busy, 10.5, "DASH-1");
        saveApplication(busy, 20, "DASH-2");
        candidates.save(new Candidate("Dashboard Idle", "idle@example.com", ""));

        List<String> lines = dashboard.summary();

        assertThat(lines).hasSize((int) candidates.count());
        assertThat(lines).contains(
                "Dashboard Busy: 2 applications, total 30.5",
                "Dashboard Idle: 0 applications, total 0.0",
                "Kwame O. 1: 4 applications, total 1000.0");
    }

    private long statementsForOneRefresh() {
        Statistics statistics = emf.unwrap(SessionFactory.class).getStatistics();
        emptyCache();
        statistics.clear();
        dashboard.summary();
        return statistics.getPrepareStatementCount();
    }

    private void saveApplication(Candidate candidate, double score, String jobRef) {
        Application application = new Application(score, jobRef, LocalDate.now());
        application.setCandidate(candidate);
        applications.save(application);
    }
}
