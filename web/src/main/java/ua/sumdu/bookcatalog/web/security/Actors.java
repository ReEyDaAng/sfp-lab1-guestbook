package ua.sumdu.bookcatalog.web.security;

import org.springframework.security.core.Authentication;
import ua.sumdu.bookcatalog.core.model.Actor;

/** Лаб 9: Authentication (Spring Security) → Actor (core): ім'я і чи є роль ADMIN. */
public final class Actors {

    private Actors() {
    }

    public static Actor of(Authentication auth) {
        if (auth == null || !auth.isAuthenticated()) {
            return null;
        }
        boolean admin = auth.getAuthorities().stream().anyMatch(a -> "ROLE_ADMIN".equals(a.getAuthority()));
        return new Actor(auth.getName(), admin);
    }
}
