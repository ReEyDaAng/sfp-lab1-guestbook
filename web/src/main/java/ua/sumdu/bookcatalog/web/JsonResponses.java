package ua.sumdu.bookcatalog.web;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import ua.sumdu.bookcatalog.core.error.BusinessRuleViolationException;
import ua.sumdu.bookcatalog.core.error.NotFoundException;
import ua.sumdu.bookcatalog.core.error.ValidationException;

import java.io.IOException;
import java.time.Instant;
import java.util.Map;

/** Запис JSON-відповідей і централізоване перетворення винятків на HTTP-коди з логуванням. */
public final class JsonResponses {

    private static final Logger log = LoggerFactory.getLogger(JsonResponses.class);

    public static final ObjectMapper MAPPER = new ObjectMapper()
            .registerModule(new JavaTimeModule())
            .disable(SerializationFeature.WRITE_DATES_AS_TIMESTAMPS);

    private static final Map<Integer, String> REASONS = Map.of(
            400, "Bad Request", 404, "Not Found", 405, "Method Not Allowed",
            409, "Conflict", 415, "Unsupported Media Type", 500, "Internal Server Error");

    private JsonResponses() {
    }

    public static void write(HttpServletResponse resp, int status, Object body) throws IOException {
        resp.setStatus(status);
        resp.setContentType("application/json;charset=UTF-8");
        MAPPER.writeValue(resp.getOutputStream(), body);
    }

    /** Мапінг винятків на коди: домен нічого не знає про HTTP, рішення приймає тільки web-шар. */
    public static void error(HttpServletRequest req, HttpServletResponse resp, Exception e) throws IOException {
        int status;
        String message;
        if (e instanceof ValidationException) {
            status = 400; message = e.getMessage();
        } else if (e instanceof NotFoundException) {
            status = 404; message = e.getMessage();
        } else if (e instanceof BusinessRuleViolationException) {
            status = 409; message = e.getMessage();
        } else if (e instanceof HttpException he) {
            status = he.status(); message = e.getMessage();
        } else {
            status = 500; message = "Internal server error"; // деталі збою — лише в журнал, не клієнту
        }

        String target = req.getMethod() + " " + req.getRequestURI()
                + (req.getQueryString() == null ? "" : "?" + req.getQueryString());
        if (status >= 500) {
            log.error("{} -> {} {}", target, status, e.getMessage(), e);
        } else {
            log.warn("{} -> {} {}", target, status, message);
        }

        if (!resp.isCommitted()) {
            resp.resetBuffer();
            if (status == 405) resp.setHeader("Allow", "GET, POST, DELETE");
            write(resp, status, new ApiError(Instant.now(), status, REASONS.getOrDefault(status, "Error"),
                    message, req.getRequestURI()));
        }
    }
}
