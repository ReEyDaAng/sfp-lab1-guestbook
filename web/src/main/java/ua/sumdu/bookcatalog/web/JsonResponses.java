package ua.sumdu.bookcatalog.web;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import java.io.IOException;

/** Запис JSON-відповідей для Servlet API; політику помилок бере з ApiErrors. */
public final class JsonResponses {


    public static final ObjectMapper MAPPER = new ObjectMapper()
            .registerModule(new JavaTimeModule())
            .disable(SerializationFeature.WRITE_DATES_AS_TIMESTAMPS);

    private JsonResponses() {
    }

    public static void write(HttpServletResponse resp, int status, Object body) throws IOException {
        resp.setStatus(status);
        resp.setContentType("application/json;charset=UTF-8");
        MAPPER.writeValue(resp.getOutputStream(), body);
    }

    /** Перетворює виняток на JSON-відповідь за спільною політикою ApiErrors. */
    public static void error(HttpServletRequest req, HttpServletResponse resp, Exception e) throws IOException {
        ApiErrors.Resolved r = ApiErrors.resolve(e);
        String target = req.getMethod() + " " + req.getRequestURI()
                + (req.getQueryString() == null ? "" : "?" + req.getQueryString());
        ApiError body = ApiErrors.report(target, req.getRequestURI(), r.status(), r.message(), e);
        if (!resp.isCommitted()) {
            resp.resetBuffer();
            if (r.status() == 405) resp.setHeader("Allow", "GET, POST, DELETE");
            write(resp, r.status(), body);
        }
    }
}
