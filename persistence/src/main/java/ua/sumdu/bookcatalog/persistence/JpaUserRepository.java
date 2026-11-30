package ua.sumdu.bookcatalog.persistence;

import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;
import ua.sumdu.bookcatalog.core.model.User;
import ua.sumdu.bookcatalog.core.port.UserRepositoryPort;
import ua.sumdu.bookcatalog.persistence.entity.UserEntity;
import ua.sumdu.bookcatalog.persistence.repository.UserRepository;

import java.util.Optional;

/** Лаб 8: адаптер порту UserRepositoryPort на Spring Data JPA. */
@Repository
@Transactional(readOnly = true)
public class JpaUserRepository implements UserRepositoryPort {

    private final UserRepository users;

    public JpaUserRepository(UserRepository users) {
        this.users = users;
    }

    @Override
    public Optional<User> findById(long id) {
        return users.findById(id).map(Mappers::toUser);
    }

    @Override
    public Optional<User> findByUsername(String username) {
        return users.findByUsername(username).map(Mappers::toUser);
    }

    @Override
    @Transactional
    public User add(String username, String role) {
        return Mappers.toUser(users.save(new UserEntity(username, role)));
    }
}
