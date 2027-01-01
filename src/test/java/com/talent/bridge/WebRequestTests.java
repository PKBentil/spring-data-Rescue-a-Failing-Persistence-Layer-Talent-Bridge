package com.talent.bridge;
import com.zaxxer.hikari.HikariDataSource;
import jakarta.persistence.EntityManagerFactory;
import org.hibernate.SessionFactory;
import org.hibernate.stat.Statistics;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.TestComponent;
import org.springframework.cache.CacheManager;
import org.springframework.context.annotation.Import;
import org.springframework.core.MethodParameter;
import org.springframework.http.MediaType;
import org.springframework.http.converter.HttpMessageConverter;
import org.springframework.http.server.ServerHttpRequest;
import org.springframework.http.server.ServerHttpResponse;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.context.WebApplicationContext;
import org.springframework.web.servlet.mvc.method.annotation.ResponseBodyAdvice;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@Import(WebRequestTests.ConnectionProbe.class)
class WebRequestTests {

    @Autowired WebApplicationContext context;
    @Autowired EntityManagerFactory emf;
    @Autowired ConnectionProbe probe;
    @Autowired CacheManager cacheManager;

    MockMvc mvc;
    Statistics statistics;

    @BeforeEach
    void setUp() {
        mvc = MockMvcBuilders.webAppContextSetup(context).build();
        cacheManager.getCache("dashboard").clear();
        statistics = emf.unwrap(SessionFactory.class).getStatistics();
        statistics.clear();
        probe.connectionsInUse = -1;
    }

    @Test
    void candidatesArePagedByTheDatabase() throws Exception {
        mvc.perform(get("/api/candidates").param("page", "1").param("size", "10"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content.length()").value(10))
                .andExpect(jsonPath("$.content[0].id").value(11))
                .andExpect(jsonPath("$.content[0].applicationCount").value(4))
                .andExpect(jsonPath("$.page.number").value(1));

        // One query for the page, one for the total. No entities means the table was not loaded and cut up in memory.
        assertThat(statistics.getPrepareStatementCount()).isEqualTo(2);
        assertThat(statistics.getEntityLoadCount()).isZero();
    }

    @ParameterizedTest
    @ValueSource(strings = {"size=101", "size=0", "page=-1", "page=2000000000"})
    void unreasonablePagesAreRefused(String query) throws Exception {
        mvc.perform(get("/api/candidates?" + query)).andExpect(status().isBadRequest());
    }

    @ParameterizedTest
    @ValueSource(strings = {"/api/candidates", "/api/dashboard"})
    void connectionIsReturnedBeforeTheResponseIsWritten(String path) throws Exception {
        mvc.perform(get(path)).andExpect(status().isOk());

        assertThat(statistics.getPrepareStatementCount()).isPositive();
        assertThat(probe.connectionsInUse).isZero();
    }

    // Runs just before each response body is written, and notes how many database connections are in use.
    @TestComponent
    @ControllerAdvice
    static class ConnectionProbe implements ResponseBodyAdvice<Object> {
        @Autowired HikariDataSource dataSource;
        int connectionsInUse;

        @Override
        public boolean supports(MethodParameter type, Class<? extends HttpMessageConverter<?>> converter) { return true; }

        @Override
        public Object beforeBodyWrite(Object body, MethodParameter type, MediaType mediaType,
                                      Class<? extends HttpMessageConverter<?>> converter,
                                      ServerHttpRequest request, ServerHttpResponse response) {
            connectionsInUse = dataSource.getHikariPoolMXBean().getActiveConnections();
            return body;
        }
    }
}
