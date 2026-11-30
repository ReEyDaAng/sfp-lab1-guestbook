package ua.sumdu.bookcatalog.web;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.security.access.AccessDeniedException;
import ua.sumdu.bookcatalog.core.error.BusinessRuleViolationException;
import ua.sumdu.bookcatalog.core.error.ForbiddenException;
import ua.sumdu.bookcatalog.core.error.NotFoundException;
import ua.sumdu.bookcatalog.core.error.ValidationException;

import java.time.Instant;
import java.util.Map;

/**
 * Політика помилок HTTP-рівня, спільна для Servlet- і Javalin-версії:
 * виняток → код статусу, уніфіковане тіло ApiError і рівень логування (WARN для 4xx, ERROR для 5xx).
 */
public final class ApiErrors {

    private static final Logger log = LoggerFactory.getLogger(ApiErrors.class);

    private static final Map<Integer, String> REASONS = Map.of(
            400, "Bad Request", 401, "Unauthorized", 403, "Forbidden", 404, "Not Found",
            405, "Method Not Allowed", 409, "Conflict", 415, "Unsupported Media Type", 500, "Internal Server Error");

    private ApiErrors() {
    }

    /** Код і повідомлення для клієнта. Деталі 5xx не розкриваються. */
    public record Resolved(int status, String message) {
    }

    public static Resolved resolve(Exception e) {
        if (e instanceof ValidationException) return new Resolved(400, e.getMessage());
        if (e instanceof NotFoundException) return new Resolved(404, e.getMessage());
        if (e instanceof BusinessRuleViolationException) return new Resolved(409, e.getMessage());
        // Лаб 9: право на відгук (core) і @RolesAllowed на методах сервісів (Spring Security)
        if (e instanceof ForbiddenException) return new Resolved(403, e.getMessage());
        if (e instanceof AccessDeniedException) return new Resolved(403, "Access denied: insufficient role");
        return new Resolved(500, "Internal server error");
    }

    /** Пише в журнал і будує тіло відповіді. {@code target} — «METHOD /path?query». */
    public static ApiError report(String target, String path, int status, String message, Exception cause) {
        if (status >= 500) {
            log.error("{} -> {} {}", target, status, cause == null ? message : cause.getMessage(), cause);
        } else {
            log.warn("{} -> {} {}", target, status, message);
        }
        return new ApiError(Instant.now(), status, REASONS.getOrDefault(status, "Error"), message, path);
    }
}
