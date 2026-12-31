package com.talent.bridge;
import com.talent.bridge.dto.ImportRow;
import com.talent.bridge.exception.ImportException;
import com.talent.bridge.model.Candidate;
import com.talent.bridge.repository.CandidateRepository;
import com.talent.bridge.service.ImportService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

// Not @Transactional on purpose. A test transaction would wrap the import and roll everything back
// at the end, which is how the original tests hid the bug. These read the tables after the real commit.
@SpringBootTest
class ImportTransactionTests {

    @Autowired ImportService importer;
    @Autowired CandidateRepository candidates;
    @Autowired JdbcTemplate jdbc;
    @Autowired PlatformTransactionManager transactionManager;

    Long candidateId;
    List<Map<String, Object>> applicationsBefore;

    @BeforeEach
    void setUp() {
        candidateId = candidates.save(new Candidate("Import Test", "import@example.com", "")).getId();
        applicationsBefore = allApplications();
    }

    @Test
    void repeatedRowRollsBackTheWholeBatchAndKeepsTheAudit() {
        assertThatThrownBy(() -> importer.importBatch("BATCH-REPEAT", "ama@partner", List.of(
                new ImportRow(candidateId, 50, "REPEAT-1"),
                new ImportRow(candidateId, 200, "REF-1-2"),
                new ImportRow(candidateId, 75, "REPEAT-2"))))
                .isInstanceOf(ImportException.class);

        assertThat(allApplications()).isEqualTo(applicationsBefore);
        assertFailedAudit("BATCH-REPEAT", "ama@partner", 3, "Row REF-1-2 has already been imported");
    }

    @Test
    void unknownCandidateRollsBackTheWholeBatchAndKeepsTheAudit() {
        assertThatThrownBy(() -> importer.importBatch("BATCH-UNKNOWN", "ama@partner", List.of(
                new ImportRow(candidateId, 50, "UNKNOWN-1"),
                new ImportRow(-1L, 50, "UNKNOWN-2"))))
                .isInstanceOf(IllegalArgumentException.class);

        assertThat(allApplications()).isEqualTo(applicationsBefore);
        assertFailedAudit("BATCH-UNKNOWN", "ama@partner", 2, "No candidate -1");
    }

    @Test
    void rowRejectedByTheDatabaseRollsBackTheWholeBatchAndKeepsTheAudit() {
        assertThatThrownBy(() -> importer.importBatch("BATCH-REJECTED", "ama@partner", List.of(
                new ImportRow(candidateId, 50, "REJECTED-1"),
                new ImportRow(candidateId, 50, "X".repeat(5000)))))
                .isInstanceOf(DataIntegrityViolationException.class);

        assertThat(allApplications()).isEqualTo(applicationsBefore);
        assertThat(audit("BATCH-REJECTED")).containsEntry("STATUS", "FAILED");
    }

    @Test
    void auditSurvivesEvenWhenTheCallersOwnTransactionRollsBack() {
        assertThatThrownBy(() -> new TransactionTemplate(transactionManager).executeWithoutResult(tx -> {
            try {
                importer.importBatch("BATCH-NESTED", "ama@partner", List.of(
                        new ImportRow(candidateId, 50, "NESTED-1"),
                        new ImportRow(candidateId, 200, "REF-1-2")));
            } catch (ImportException e) {
                throw new IllegalStateException(e);
            }
        })).isInstanceOf(IllegalStateException.class);

        assertThat(allApplications()).isEqualTo(applicationsBefore);
        assertFailedAudit("BATCH-NESTED", "ama@partner", 2, "Row REF-1-2 has already been imported");
    }

    @Test
    void successfulImportRecordsWhoImportedEachApplicationAndWhen() throws ImportException {
        importer.importBatch("BATCH-GOOD", "ama@partner", List.of(
                new ImportRow(candidateId, 10, "GOOD-1"),
                new ImportRow(candidateId, 20, "GOOD-2")));

        assertThat(audit("BATCH-GOOD")).containsEntry("STATUS", "COMPLETED").containsEntry("FAILURE_REASON", null);
        assertThat(jdbc.queryForList("""
                select a.job_ref, i.imported_by, i.at is not null as has_time
                from applications a join import_audit i on i.id = a.import_audit_id
                where i.batch_ref = ? order by a.job_ref""", "BATCH-GOOD"))
                .containsExactly(
                        Map.of("JOB_REF", "GOOD-1", "IMPORTED_BY", "ama@partner", "HAS_TIME", true),
                        Map.of("JOB_REF", "GOOD-2", "IMPORTED_BY", "ama@partner", "HAS_TIME", true));
    }

    @Test
    void databaseItselfRefusesARepeatedJobReference() {
        String insert = "insert into applications (candidate_id, job_ref, score) values (?, ?, 1)";
        assertThatThrownBy(() -> jdbc.update(insert, candidateId, "REF-1-1"))
                .isInstanceOf(DataIntegrityViolationException.class);
    }

    private void assertFailedAudit(String batchRef, String importedBy, int rowCount, String reason) {
        assertThat(audit(batchRef))
                .containsEntry("STATUS", "FAILED")
                .containsEntry("IMPORTED_BY", importedBy)
                .containsEntry("ROW_COUNT", rowCount)
                .containsEntry("FAILURE_REASON", reason);
        assertThat(audit(batchRef).get("FINISHED_AT")).isNotNull();
    }

    private List<Map<String, Object>> allApplications() {
        return jdbc.queryForList("select * from applications order by id");
    }

    // Fails unless there is exactly one record for the batch.
    private Map<String, Object> audit(String batchRef) {
        return jdbc.queryForMap("select * from import_audit where batch_ref = ?", batchRef);
    }
}
