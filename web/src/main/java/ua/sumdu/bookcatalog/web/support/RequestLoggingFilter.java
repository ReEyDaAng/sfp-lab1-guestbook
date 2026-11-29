package ua.sumdu.bookcatalog.web.support;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;

/**
 * Журнал HTTP-запитів (аналог app.before/after з лаб 3). Будь-який бін типу Filter
 * Spring Boot автоматично реєструє у вбудованому Tomcat — окремої конфігурації не потрібно.
 */
@Component
public class RequestLoggingFilter extends OncePerRequestFilter {

    private static final Logger log = LoggerFactory.getLogger(RequestLoggingFilter.class);

    @Override
    protected void doFilterInternal(HttpServletRequest req, HttpServletResponse resp, FilterChain chain)
            throws ServletException, IOException {
        String target = req.getMethod() + " " + req.getRequestURI()
                + (req.getQueryString() == null ? "" : "?" + req.getQueryString());
        long start = System.nanoTime();
        log.info("--> {}", target);
        try {
            chain.doFilter(req, resp);
        } finally {
            log.info("<-- {} {} ({} ms)", resp.getStatus(), target, (System.nanoTime() - start) / 1_000_000);
        }
    }

    /** Статичні файли не логуємо, щоб не засмічувати журнал. */
    @Override
    protected boolean shouldNotFilter(HttpServletRequest req) {
        String uri = req.getRequestURI();
        return uri.endsWith(".css") || uri.endsWith(".ico") || uri.endsWith(".html") || uri.equals("/");
    }
}
