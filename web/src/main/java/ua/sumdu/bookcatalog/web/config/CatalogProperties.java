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
        @DefaultValue Comments comments,
        @DefaultValue Security security) {

    /** Лаб 10: banned-words — слова, з якими відгук не приймається (InappropriateCommentException). */
    public record Comments(@DefaultValue("24h") Duration deleteWindow, @DefaultValue({}) java.util.List<String> bannedWords) {
    }

    /** Лаб 9: catalog.security.require-email-confirmation — чи активувати акаунт лише після переходу за посиланням з листа. */
    public record Security(@DefaultValue("true") boolean requireEmailConfirmation) {
    }
}
