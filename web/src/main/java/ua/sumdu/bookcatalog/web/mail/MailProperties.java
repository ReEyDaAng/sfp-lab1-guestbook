package ua.sumdu.bookcatalog.web.mail;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.bind.DefaultValue;

/**
 * Параметри сповіщень (catalog.mail.* в application.yaml).
 * Адреси беруться зі змінних середовища MAIL_TO / MAIL_FROM / MAIL_USERNAME — у репозиторії облікових даних немає.
 */
@ConfigurationProperties(prefix = "catalog.mail")
public record MailProperties(
        @DefaultValue("true") boolean enabled,
        String to,
        String from,
        @DefaultValue("http://localhost:8081") String baseUrl,
        String logoUrl) {

    public boolean configured() {
        return enabled && to != null && !to.isBlank() && from != null && !from.isBlank();
    }

    /** Лаб 9: для листа підтвердження адресат — сам користувач, потрібен лише відправник. */
    public boolean canSend() {
        return enabled && from != null && !from.isBlank();
    }
}
