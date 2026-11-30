package ua.sumdu.bookcatalog.core.service;

import ua.sumdu.bookcatalog.core.error.NotFoundException;
import ua.sumdu.bookcatalog.core.error.ValidationException;
import ua.sumdu.bookcatalog.core.model.User;
import ua.sumdu.bookcatalog.core.port.UserRepositoryPort;

/** Сценарії роботи з користувачами (лаб 8). */
public class UserService {

    private final UserRepositoryPort users;

    public UserService(UserRepositoryPort users) {
        this.users = users;
    }

    public User findById(long id) {
        ValidationException.requirePositiveId(id, "User id");
        return users.findById(id).orElseThrow(() -> new NotFoundException("User " + id + " not found"));
    }
}
