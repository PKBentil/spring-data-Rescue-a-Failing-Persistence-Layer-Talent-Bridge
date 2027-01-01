package com.talent.bridge;
import com.talent.bridge.dto.ImportRow;
import com.talent.bridge.exception.ImportException;
import com.talent.bridge.service.DashboardService;
import com.talent.bridge.service.ImportService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

// Uses the real Redis cache settings, pointed at a port where nothing is listening.
@SpringBootTest(properties = {
        "spring.cache.type=redis",
        "spring.data.redis.port=1",
        "spring.datasource.url=jdbc:h2:mem:redisdown;DB_CLOSE_DELAY=-1"})
class RedisDownTests {

    @Autowired DashboardService dashboard;
    @Autowired ImportService importer;

    @Test
    void dashboardAndImportsStillWork() throws ImportException {
        assertThat(dashboard.summary()).contains("Akosua M. 1: 4 applications, total 1000.0");

        importer.importBatch("REDIS-DOWN", "ama@partner", List.of(new ImportRow(1L, 50, "REDIS-DOWN-1")));

        assertThat(dashboard.summary()).contains("Akosua M. 1: 5 applications, total 1050.0");
    }
}
