package ua.sumdu.bookcatalog.core.port;

import ua.sumdu.bookcatalog.core.model.User;

import java.util.Optional;

/** Вихідний порт: користувачі. Реалізується в модулі persistence (JPA). */
public interface UserRepositoryPort {

    Optional<User> findById(long id);

    Optional<User> findByUsername(String username);

    /** Створює користувача з указаною роллю і повертає його з ідентифікатором. */
    User add(String username, String role);
}
