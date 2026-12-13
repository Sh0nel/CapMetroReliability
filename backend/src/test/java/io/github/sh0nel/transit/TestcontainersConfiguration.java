package io.github.sh0nel.transit;

import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.context.annotation.Bean;
import org.testcontainers.postgresql.PostgreSQLContainer;
import org.testcontainers.utility.DockerImageName;

/**
 * Starts a throwaway PostGIS database in Docker for integration tests. {@code @ServiceConnection}
 * points Spring Boot's DataSource at it, so tests need no connection settings of their own.
 */
@TestConfiguration(proxyBeanMethods = false)
class TestcontainersConfiguration {

    /**
     * Same image as compose.yaml. The PostGIS image is Postgres plus extensions, so it's declared a
     * compatible substitute for the official "postgres" image that PostgreSQLContainer expects.
     */
    static final DockerImageName POSTGIS_IMAGE =
            DockerImageName.parse("postgis/postgis:18-3.7").asCompatibleSubstituteFor("postgres");

    @Bean
    @ServiceConnection
    PostgreSQLContainer postgresContainer() {
        return new PostgreSQLContainer(POSTGIS_IMAGE);
    }
}
