package ua.sumdu.bookcatalog.core.model;

/**
 * Лаб 9: хто виконує дію. Web-шар будує його з автентифікованого користувача Spring Security,
 * тож домен перевіряє права (власник / адміністратор), нічого не знаючи про фреймворк.
 */
public record Actor(String username, boolean admin) {

    public static Actor user(String username) {
        return new Actor(username, false);
    }

    public static Actor admin(String username) {
        return new Actor(username, true);
    }
}
