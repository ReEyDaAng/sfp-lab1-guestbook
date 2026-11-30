package ua.sumdu.bookcatalog.persistence.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import ua.sumdu.bookcatalog.persistence.entity.UserEntity;

import java.util.Optional;

public interface UserRepository extends JpaRepository<UserEntity, Long> {

    Optional<UserEntity> findByUsername(String username);
}
