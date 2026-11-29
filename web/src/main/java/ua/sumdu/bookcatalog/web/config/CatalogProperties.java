package ua.sumdu.bookcatalog.web.config;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.bind.DefaultValue;

import java.time.Duration;

/**
 * Власні параметри застосунку з application.yaml (префікс {@code catalog}).
 * Spring Boot прив'язує їх до record і перетворює типи: "24h" → Duration, "10" → int.
 */
@ConfigurationProperties(prefix = "catalog")
public record CatalogProperties(
        @DefaultValue("Каталог книг") String title,
        @DefaultValue("10") int defaultPageSize,
        @DefaultValue("true") boolean seedDemoData,
        @DefaultValue Comments comments) {

    public record Comments(@DefaultValue("24h") Duration deleteWindow) {
    }
}
