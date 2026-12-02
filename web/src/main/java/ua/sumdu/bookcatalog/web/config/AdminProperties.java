package ua.sumdu.bookcatalog.web.config;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.bind.DefaultValue;

/**
 * Комплексна лаба: обліковий запис адміністратора (catalog.admin.* ← змінні середовища APP_ADMIN_*).
 * Якщо пароль порожній, адміністратор не створюється (локальна розробка використовує демо-акаунти з V4).
 */
@ConfigurationProperties(prefix = "catalog.admin")
public record AdminProperties(
        @DefaultValue("admin") String username,
        @DefaultValue("admin@bookcatalog.local") String email,
        String password) {

    public boolean configured() {
        return password != null && !password.isBlank();
    }
}
