package ua.sumdu.bookcatalog.web.security;

import org.springframework.security.core.userdetails.User;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;
import ua.sumdu.bookcatalog.core.model.UserAccount;
import ua.sumdu.bookcatalog.core.service.UserService;

/**
 * Лаб 9: власний UserDetailsService — Spring Security завантажує користувача з БД під час входу.
 * Ланцюжок: DaoAuthenticationProvider → цей сервіс → UserService (core) → UserRepositoryPort → JPA.
 * Перевірку пароля (BCrypt) і прапорця enabled виконує сам DaoAuthenticationProvider.
 */
@Service
public class DatabaseUserDetailsService implements UserDetailsService {

    private final UserService users;

    public DatabaseUserDetailsService(UserService users) {
        this.users = users;
    }

    @Override
    public UserDetails loadUserByUsername(String username) {
        UserAccount account = users.findAccount(username)
                .orElseThrow(() -> new UsernameNotFoundException("User '" + username + "' not found"));
        return User.withUsername(account.username())
                .password(account.passwordHash() == null ? "" : account.passwordHash())
                .roles(account.role())                    // USER → ROLE_USER, ADMIN → ROLE_ADMIN
                .disabled(!account.canLogIn())            // не підтверджено або немає пароля → DisabledException
                .build();
    }
}
