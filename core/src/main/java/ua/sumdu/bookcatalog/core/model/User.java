package ua.sumdu.bookcatalog.core.model;

/**
 * Користувач, який залишає відгуки (лаб 8). Пароль у доменній моделі навмисно відсутній:
 * це деталь автентифікації, яку зберігає лише рівень persistence (UserEntity).
 */
public record User(long id, String username, String role) {

    /** Лаб 9: префікс ролей Spring Security додається у web-шарі (ROLE_USER, ROLE_ADMIN). */

    public static final String ROLE_USER = "USER";
    public static final String ROLE_ADMIN = "ADMIN";
}
