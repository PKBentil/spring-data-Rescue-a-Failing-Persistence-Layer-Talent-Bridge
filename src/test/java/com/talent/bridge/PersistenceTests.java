package com.talent.bridge;
import com.talent.bridge.dto.ImportRow;
import com.talent.bridge.exception.ImportException;
import com.talent.bridge.model.Candidate;
import com.talent.bridge.repository.CandidateRepository;
import com.talent.bridge.service.DashboardService;
import com.talent.bridge.service.ImportService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

// The tests the team runs. They pass. Staging is another matter.
@SpringBootTest
class PersistenceTests {

    @Autowired ImportService importer;
    @Autowired DashboardService dashboard;
    @Autowired CandidateRepository candidates;

    @Test
    @Transactional
    void cleanImportSucceeds() throws ImportException {
        Candidate p = candidates.save(new Candidate("Test", "test@example.com", ""));
        importer.importBatch("BATCH-OK", List.of(
                new ImportRow(p.getId(), 10, "TEST-A"),
                new ImportRow(p.getId(), 20, "TEST-B")));
        // no exception: the happy path works
    }

    @Test
    void dashboardProducesASummary() {
        List<String> lines = dashboard.summary();
        assertThat(lines).isNotEmpty();
    }
}
