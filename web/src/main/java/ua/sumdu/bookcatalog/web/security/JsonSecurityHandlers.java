package ua.sumdu.bookcatalog.web.security;

import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.http.MediaType;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.web.AuthenticationEntryPoint;
import org.springframework.security.web.access.AccessDeniedHandler;
import ua.sumdu.bookcatalog.web.ApiError;
import ua.sumdu.bookcatalog.web.ApiErrors;

import java.io.IOException;

/**
 * Лаб 9: відповіді ланцюга API на порушення безпеки в єдиному форматі ApiError:
 * 401 — немає (або невірні) облікові дані, 403 — автентифікований, але роль не дозволяє.
 */
class JsonSecurityHandlers implements AuthenticationEntryPoint, AccessDeniedHandler {

    private final ObjectMapper objectMapper;

    JsonSecurityHandlers(ObjectMapper objectMapper) {
        this.objectMapper = objectMapper;
    }

    @Override
    public void commence(HttpServletRequest req, HttpServletResponse res, AuthenticationException e) throws IOException {
        res.setHeader("WWW-Authenticate", "Basic realm=\"Book Catalog API\"");
        write(req, res, 401, "Authentication required: use HTTP Basic credentials");
    }

    @Override
    public void handle(HttpServletRequest req, HttpServletResponse res, AccessDeniedException e) throws IOException {
        SecurityAudit.accessDenied(req);
        write(req, res, 403, "Access denied: insufficient role");
    }

    private void write(HttpServletRequest req, HttpServletResponse res, int status, String message) throws IOException {
        String target = req.getMethod() + " " + req.getRequestURI();
        ApiError body = ApiErrors.report(target, req.getRequestURI(), status, message, null);
        res.setStatus(status);
        res.setContentType(MediaType.APPLICATION_JSON_VALUE);
        res.setCharacterEncoding("UTF-8");
        objectMapper.writeValue(res.getOutputStream(), body);
    }
}
