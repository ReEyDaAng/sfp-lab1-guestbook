package ua.sumdu.bookcatalog.web.security;

import jakarta.servlet.http.HttpServletRequest;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.event.EventListener;
import org.springframework.security.authentication.event.AbstractAuthenticationFailureEvent;
import org.springframework.security.authentication.event.InteractiveAuthenticationSuccessEvent;
import org.springframework.security.authentication.event.LogoutSuccessEvent;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.authentication.WebAuthenticationDetails;
import org.springframework.stereotype.Component;

/**
 * Лаб 9: аудит подій безпеки в окремий журнал «security.audit».
 * Spring Security публікує події входу/виходу як події ApplicationContext — слухаємо їх через @EventListener.
 */
@Component
public class SecurityAudit {

    private static final Logger audit = LoggerFactory.getLogger("security.audit");

    /** Успішний вхід через форму /login. */
    @EventListener
    public void onLogin(InteractiveAuthenticationSuccessEvent e) {
        Authentication a = e.getAuthentication();
        audit.info("LOGIN_SUCCESS user='{}' roles={} ip={}", a.getName(), a.getAuthorities(), ip(a));
    }

    /** Невдалий вхід (форма або HTTP Basic): невірний пароль, невідомий користувач, не підтверджений акаунт. */
    @EventListener
    public void onFailure(AbstractAuthenticationFailureEvent e) {
        Authentication a = e.getAuthentication();
        audit.warn("LOGIN_FAILURE user='{}' reason={} ip={}", a.getName(),
                e.getException().getClass().getSimpleName(), ip(a));
    }

    /** POST /logout. */
    @EventListener
    public void onLogout(LogoutSuccessEvent e) {
        audit.info("LOGOUT user='{}' ip={}", e.getAuthentication().getName(), ip(e.getAuthentication()));
    }

    static void accessDenied(HttpServletRequest req) {
        Authentication a = SecurityContextHolder.getContext().getAuthentication();
        audit.warn("ACCESS_DENIED user='{}' {} {} ip={}", a == null ? "anonymous" : a.getName(),
                req.getMethod(), req.getRequestURI(), req.getRemoteAddr());
    }

    public static void registered(String username, boolean needsConfirmation, String ip) {
        audit.info("REGISTER user='{}' confirmationRequired={} ip={}", username, needsConfirmation, ip);
    }

    public static void confirmed(String username, String ip) {
        audit.info("EMAIL_CONFIRMED user='{}' ip={}", username, ip);
    }

    private static String ip(Authentication a) {
        return a.getDetails() instanceof WebAuthenticationDetails d ? d.getRemoteAddress() : "-";
    }
}
