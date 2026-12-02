package ua.sumdu.bookcatalog.web.config;

import org.junit.jupiter.api.Test;
import org.springframework.boot.logging.DeferredLogs;
import org.springframework.mock.env.MockEnvironment;

import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Комплексна лаба: перетворення Render-URL postgresql://… на JDBC-URL. */
class DatabaseUrlEnvironmentPostProcessorTest {

    @Test
    void renderInternalUrlWithoutPort() {
        Map<String, Object> p = DatabaseUrlEnvironmentPostProcessor.convert(
                "postgresql://bookcatalog:s3cr%40t@dpg-abc123-a/bookcatalog");
        assertEquals("jdbc:postgresql://dpg-abc123-a/bookcatalog", p.get("spring.datasource.url"));
        assertEquals("bookcatalog", p.get("spring.datasource.username"));
        assertEquals("s3cr@t", p.get("spring.datasource.password"), "percent-encoding is decoded");
    }

    @Test
    void externalUrlWithPortAndQuery() {
        Map<String, Object> p = DatabaseUrlEnvironmentPostProcessor.convert(
                "postgres://u:p@dpg-abc123-a.oregon-postgres.render.com:5432/db?sslmode=require");
        assertEquals("jdbc:postgresql://dpg-abc123-a.oregon-postgres.render.com:5432/db?sslmode=require",
                p.get("spring.datasource.url"));
    }

    @Test
    void jdbcUrlIsLeftUntouched() {
        assertTrue(DatabaseUrlEnvironmentPostProcessor.convert("jdbc:postgresql://localhost:5432/db").isEmpty());
        assertTrue(DatabaseUrlEnvironmentPostProcessor.convert(null).isEmpty());
    }

    @Test
    void convertedValuesOverrideEnvironment() {
        MockEnvironment env = new MockEnvironment()
                .withProperty("spring.datasource.url", "postgresql://alice:pw@db:5432/catalog")
                .withProperty("spring.datasource.username", "ignored");
        new DatabaseUrlEnvironmentPostProcessor(new DeferredLogs()).postProcessEnvironment(env, null);
        assertEquals("jdbc:postgresql://db:5432/catalog", env.getProperty("spring.datasource.url"));
        assertEquals("alice", env.getProperty("spring.datasource.username"));
        assertEquals("pw", env.getProperty("spring.datasource.password"));
    }
}
