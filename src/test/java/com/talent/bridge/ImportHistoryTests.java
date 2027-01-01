package com.talent.bridge;
import com.talent.bridge.dto.ImportRow;
import com.talent.bridge.exception.ImportException;
import com.talent.bridge.service.ImportService;
import jakarta.persistence.EntityManagerFactory;
import org.hibernate.SessionFactory;
import org.hibernate.stat.Statistics;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.hamcrest.Matchers.contains;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

// Has its own database, so the history holds only the three imports made here.
@SpringBootTest(properties = "spring.datasource.url=jdbc:h2:mem:importhistory;DB_CLOSE_DELAY=-1")
class ImportHistoryTests {

    @Autowired WebApplicationContext context;
    @Autowired ImportService importer;
    @Autowired EntityManagerFactory emf;
    @Autowired JdbcTemplate jdbc;

    MockMvc mvc;

    @BeforeEach
    void setUp() throws ImportException {
        mvc = MockMvcBuilders.webAppContextSetup(context).build();
        jdbc.update("delete from applications where import_audit_id is not null");
        jdbc.update("delete from import_audit");
        importer.importBatch("FIRST", "ama@partner", List.of(new ImportRow(1L, 10, "HIST-1"), new ImportRow(2L, 20, "HIST-2")));
        assertThatThrownBy(() -> importer.importBatch("SECOND", "kojo@partner", List.of(
                new ImportRow(1L, 10, "HIST-3"), new ImportRow(1L, 10, "HIST-1"))));
        importer.importBatch("THIRD", "ama@partner", List.of(new ImportRow(3L, 30, "HIST-4")));
    }

    @Test
    void listsEveryAttemptNewestFirst() throws Exception {
        mvc.perform(get("/api/imports"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[*].batchRef", contains("THIRD", "SECOND", "FIRST")))
                .andExpect(jsonPath("$.content[2].rowsSaved").value(2));
    }

    @Test
    void failedImportsShowWhoRanThemAndWhyNothingWasSaved() throws Exception {
        mvc.perform(get("/api/imports").param("status", "FAILED"))
                .andExpect(jsonPath("$.content.length()").value(1))
                .andExpect(jsonPath("$.content[0].batchRef").value("SECOND"))
                .andExpect(jsonPath("$.content[0].importedBy").value("kojo@partner"))
                .andExpect(jsonPath("$.content[0].startedAt").exists())
                .andExpect(jsonPath("$.content[0].rowsReceived").value(2))
                .andExpect(jsonPath("$.content[0].rowsSaved").value(0))
                .andExpect(jsonPath("$.content[0].failureReason").value("Row HIST-1 has already been imported"));
    }

    @Test
    void findsTheImportBehindAnApplicationInOneQuery() throws Exception {
        Statistics statistics = emf.unwrap(SessionFactory.class).getStatistics();
        statistics.clear();

        mvc.perform(get("/api/imports/for-application").param("jobRef", "HIST-2"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.batchRef").value("FIRST"))
                .andExpect(jsonPath("$.importedBy").value("ama@partner"));

        assertThat(statistics.getPrepareStatementCount()).isEqualTo(1);
    }

    @Test
    void applicationsThatWereNotImportedHaveNoImport() throws Exception {
        mvc.perform(get("/api/imports/for-application").param("jobRef", "REF-1-1")).andExpect(status().isNotFound());
        mvc.perform(get("/api/imports/for-application").param("jobRef", "HIST-3")).andExpect(status().isNotFound());
    }

    @Test
    void unknownStatusIsRefused() throws Exception {
        mvc.perform(get("/api/imports").param("status", "LOST")).andExpect(status().isBadRequest());
    }
}
