package ua.sumdu.bookcatalog.core.port;

/**
 * Лаб 9: вихідний порт хешування паролів. Реалізацію (BCryptPasswordEncoder) надає web-шар,
 * тож core не знає ні алгоритму, ні Spring Security, а пароль ніколи не зберігається відкритим.
 */
@FunctionalInterface
public interface PasswordHasher {

    String hash(String rawPassword);
}
