package ua.sumdu.bookcatalog.core.port;

import ua.sumdu.bookcatalog.core.model.User;
import ua.sumdu.bookcatalog.core.model.UserAccount;

import java.util.Optional;

/** Вихідний порт: користувачі. Реалізується в модулі persistence (JPA). */
public interface UserRepositoryPort {

    Optional<User> findById(long id);

    Optional<User> findByUsername(String username);

    /** Створює користувача з указаною роллю і повертає його з ідентифікатором. */
    User add(String username, String role);

    // ---------- Лаб 9: облікові записи ----------

    /** Обліковий запис для входу (з хешем пароля). */
    Optional<UserAccount> findAccountByUsername(String username);

    boolean existsByUsername(String username);

    boolean existsByEmail(String email);

    /** Зберігає зареєстрованого користувача; confirmationCode == null — підтвердження не потрібне. */
    User register(String username, String email, String passwordHash, String role, boolean enabled, String confirmationCode);

    /** Активує обліковий запис за кодом із листа і видаляє код (одноразовий). */
    Optional<User> confirm(String confirmationCode);
}
