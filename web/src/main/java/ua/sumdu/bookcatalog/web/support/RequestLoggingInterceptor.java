package ua.sumdu.bookcatalog.web.support;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.method.HandlerMethod;
import org.springframework.web.servlet.HandlerInterceptor;

/**
 * Перехоплювач Spring MVC (зареєстрований у WebConfig). На відміну від сервлетного фільтра,
 * працює всередині DispatcherServlet і знає, який метод контролера обробляє запит.
 */
@Component
public class RequestLoggingInterceptor implements HandlerInterceptor {

    private static final Logger log = LoggerFactory.getLogger(RequestLoggingInterceptor.class);
    private static final String START = RequestLoggingInterceptor.class.getName() + ".start";

    @Override
    public boolean preHandle(HttpServletRequest req, HttpServletResponse resp, Object handler) {
        req.setAttribute(START, System.nanoTime());
        String target = handler instanceof HandlerMethod hm
                ? hm.getBeanType().getSimpleName() + "#" + hm.getMethod().getName() : handler.getClass().getSimpleName();
        log.info("--> {} -> {}", target(req), target);
        return true;
    }

    @Override
    public void afterCompletion(HttpServletRequest req, HttpServletResponse resp, Object handler, Exception ex) {
        Object start = req.getAttribute(START);
        long ms = start instanceof Long s ? (System.nanoTime() - s) / 1_000_000 : -1;
        log.info("<-- {} {} ({} ms)", resp.getStatus(), target(req), ms);
    }

    private static String target(HttpServletRequest req) {
        return req.getMethod() + " " + req.getRequestURI() + (req.getQueryString() == null ? "" : "?" + req.getQueryString());
    }
}
