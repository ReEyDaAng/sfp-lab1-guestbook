package ua.sumdu.bookcatalog.core.model;

/**
 * Лаб 9: обліковий запис для автентифікації — користувач разом із хешем пароля.
 * passwordHash == null — користувач без пароля (створений як автор відгуку до лаб 9), увійти не може;
 * enabled == false — реєстрацію ще не підтверджено за посиланням з листа.
 */
public record UserAccount(long id, String username, String email, String passwordHash, String role, boolean enabled) {

    public boolean canLogIn() {
        return enabled && passwordHash != null && !passwordHash.isEmpty();
    }
}
