package com.talent.bridge.bootstrap;
import com.talent.bridge.dto.ImportRow;
import com.talent.bridge.service.DashboardService;
import com.talent.bridge.service.ImportService;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Profile;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

import java.util.List;

// Run with:  mvn spring-boot:run -Dspring-boot.run.profiles=staging
// This reproduces what fails in staging. Watch the SQL log while it runs.
@Component
@Profile("staging")
@Order(2)
public class StagingSimulation implements CommandLineRunner {

    private final DashboardService dashboard;
    private final ImportService importer;

    public StagingSimulation(DashboardService dashboard, ImportService importer) {
        this.dashboard = dashboard;
        this.importer = importer;
    }

    @Override
    public void run(String... args) {
        System.out.println("=== staging: one dashboard refresh (watch the SQL log) ===");
        System.out.println(dashboard.summary().size() + " dashboard lines");

        System.out.println("=== staging: import a batch that repeats an earlier row ===");
        try {
            importer.importBatch("BATCH-RERUN", List.of(
                    new ImportRow(1L, 50, "NEW-1"),
                    new ImportRow(1L, 200, "REF-1-2"),
                    new ImportRow(1L, 75, "NEW-2")));
        } catch (Exception e) {
            System.out.println("import failed: " + e.getMessage());
        }
        System.out.println("=== now check the database: how many rows from BATCH-RERUN persisted, "
                + "and is there an audit record for it? ===");
    }
}
