package io.github.sh0nel.transit;

import static org.assertj.core.api.Assertions.assertThat;

import org.flywaydb.core.Flyway;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.assertj.MockMvcTester;

/** Smoke test: the whole application starts against a real Postgres and reports itself healthy. */
@Import(TestcontainersConfiguration.class)
@SpringBootTest
@AutoConfigureMockMvc
class TransitReliabilityApplicationTests {

    @Autowired
    private JdbcTemplate jdbc;

    @Autowired
    private Flyway flyway;

    @Autowired
    private MockMvcTester mvc;

    @Test
    void connectsToPostgres18() {
        assertThat(jdbc.queryForObject("SHOW server_version", String.class)).startsWith("18.");
    }

    @Test
    void appliesAllFlywayMigrationsOnStartup() {
        assertThat(flyway.info().pending()).isEmpty();
    }

    @Test
    void healthEndpointReportsUp() {
        // The overall status includes the database health check, so UP also means the DB is reachable.
        assertThat(mvc.get().uri("/actuator/health"))
                .hasStatusOk()
                .bodyJson()
                .extractingPath("$.status")
                .isEqualTo("UP");
    }
}
