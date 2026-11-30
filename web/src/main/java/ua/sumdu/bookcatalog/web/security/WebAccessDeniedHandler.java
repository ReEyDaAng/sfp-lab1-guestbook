package ua.sumdu.bookcatalog.web.security;

import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.web.access.AccessDeniedHandler;
import org.springframework.security.web.access.AccessDeniedHandlerImpl;
import org.springframework.stereotype.Component;

import java.io.IOException;

/** Лаб 9: порушення прав на сторінках — запис аудиту і forward на /403 (статус 403 Forbidden). */
@Component
public class WebAccessDeniedHandler implements AccessDeniedHandler {

    private final AccessDeniedHandlerImpl delegate = new AccessDeniedHandlerImpl();

    public WebAccessDeniedHandler() {
        delegate.setErrorPage("/403");
    }

    @Override
    public void handle(HttpServletRequest req, HttpServletResponse res, AccessDeniedException e)
            throws IOException, ServletException {
        SecurityAudit.accessDenied(req);
        delegate.handle(req, res, e);
    }
}
