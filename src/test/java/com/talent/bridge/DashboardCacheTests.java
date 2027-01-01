package com.talent.bridge;
import com.talent.bridge.dto.ImportRow;
import com.talent.bridge.exception.ImportException;
import com.talent.bridge.model.Candidate;
import com.talent.bridge.repository.CandidateRepository;
import com.talent.bridge.service.DashboardService;
import com.talent.bridge.service.ImportService;
import jakarta.persistence.EntityManagerFactory;
import org.hibernate.SessionFactory;
import org.hibernate.stat.Statistics;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.cache.CacheManager;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@SpringBootTest
class DashboardCacheTests {

    @Autowired DashboardService dashboard;
    @Autowired ImportService importer;
    @Autowired CandidateRepository candidates;
    @Autowired EntityManagerFactory emf;
    @Autowired CacheManager cacheManager;
    @Autowired PlatformTransactionManager transactionManager;

    Statistics statistics;
    Long candidateId;

    @BeforeEach
    void setUp() {
        candidateId = candidates.save(new Candidate("Cache Test", "cache@example.com", "")).getId();
        cacheManager.getCache("dashboard").clear();
        dashboard.summary();
        statistics = emf.unwrap(SessionFactory.class).getStatistics();
        statistics.clear();
    }

    @Test
    void secondRefreshDoesNotTouchTheDatabase() {
        dashboard.summary();

        assertThat(statistics.getPrepareStatementCount()).isZero();
        assertThat(statistics.getSessionOpenCount()).isZero();
    }

    @Test
    void successfulImportShowsOnTheNextRefresh() throws ImportException {
        importer.importBatch("CACHE-GOOD", "ama@partner", List.of(new ImportRow(candidateId, 42, "CACHE-1")));

        assertThat(dashboard.summary()).contains("Cache Test: 1 applications, total 42.0");
    }

    @Test
    void failedImportLeavesTheCacheAlone() {
        assertThatThrownBy(() -> importer.importBatch("CACHE-BAD", "ama@partner", List.of(
                new ImportRow(candidateId, 42, "CACHE-2"),
                new ImportRow(candidateId, 42, "REF-1-1"))))
                .isInstanceOf(ImportException.class);

        statistics.clear();
        dashboard.summary();
        assertThat(statistics.getPrepareStatementCount()).isZero();
    }

    // Clearing before the commit would let another request cache the old figures again.
    @Test
    void cacheIsClearedOnlyAfterTheImportCommits() {
        new TransactionTemplate(transactionManager).executeWithoutResult(tx -> {
            try {
                importer.importBatch("CACHE-ORDER", "ama@partner", List.of(new ImportRow(candidateId, 42, "CACHE-3")));
            } catch (ImportException e) {
                throw new IllegalStateException(e);
            }
            assertThat(cacheManager.getCache("dashboard").get("summary")).isNotNull();
        });

        assertThat(cacheManager.getCache("dashboard").get("summary")).isNull();
    }
}
