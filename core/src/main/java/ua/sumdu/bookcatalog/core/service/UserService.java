package ua.sumdu.bookcatalog.core.service;

import jakarta.transaction.Transactional;
import ua.sumdu.bookcatalog.core.error.DuplicateUserException;
import ua.sumdu.bookcatalog.core.error.NotFoundException;
import ua.sumdu.bookcatalog.core.error.ValidationException;
import ua.sumdu.bookcatalog.core.model.Registration;
import ua.sumdu.bookcatalog.core.model.User;
import ua.sumdu.bookcatalog.core.model.UserAccount;
import ua.sumdu.bookcatalog.core.port.PasswordHasher;
import ua.sumdu.bookcatalog.core.port.UserRepositoryPort;

import java.util.Locale;
import java.util.Optional;
import java.util.UUID;
import java.util.regex.Pattern;

/** Сценарії роботи з користувачами: пошук (лаб 8), реєстрація і підтвердження e-mail (лаб 9). */
public class UserService {

    public static final int USERNAME_MIN = 3;
    public static final int USERNAME_MAX = 32;
    public static final int PASSWORD_MIN = 8;
    /** BCrypt враховує лише перші 72 байти пароля. */
    public static final int PASSWORD_MAX = 72;
    public static final int EMAIL_MAX = 254;

    private static final Pattern USERNAME = Pattern.compile("[\\p{L}\\p{N}_.-]+");
    private static final Pattern EMAIL = Pattern.compile("[^@\\s]+@[^@\\s]+\\.[^@\\s]+");

    private final UserRepositoryPort users;
    private final PasswordHasher hasher;

    public UserService(UserRepositoryPort users, PasswordHasher hasher) {
        this.users = users;
        this.hasher = hasher;
    }

    public User findById(long id) {
        ValidationException.requirePositiveId(id, "User id");
        return users.findById(id).orElseThrow(() -> new NotFoundException("User " + id + " not found"));
    }

    /** Лаб 9: обліковий запис для автентифікації (використовує UserDetailsService у web-шарі). */
    public Optional<UserAccount> findAccount(String username) {
        return username == null ? Optional.empty() : users.findAccountByUsername(username.strip());
    }

    /**
     * Лаб 9: реєстрація. Роль — USER за замовчуванням; пароль зберігається лише як хеш.
     * Якщо потрібне підтвердження e-mail, обліковий запис створюється вимкненим і отримує
     * одноразовий код для посилання /confirm?code=…
     */
    @Transactional
    public Registration register(String username, String email, String rawPassword, boolean requireConfirmation) {
        String u = username == null ? "" : username.strip();
        if (u.length() < USERNAME_MIN || u.length() > USERNAME_MAX) {
            throw new ValidationException("Username must be " + USERNAME_MIN + "–" + USERNAME_MAX + " characters long");
        }
        if (!USERNAME.matcher(u).matches()) {
            throw new ValidationException("Username may contain only letters, digits, '_', '.', '-'");
        }
        String e = email == null ? "" : email.strip().toLowerCase(Locale.ROOT);
        if (e.length() > EMAIL_MAX || !EMAIL.matcher(e).matches()) {
            throw new ValidationException("E-mail address is invalid");
        }
        if (rawPassword == null || rawPassword.length() < PASSWORD_MIN || rawPassword.length() > PASSWORD_MAX) {
            throw new ValidationException("Password must be " + PASSWORD_MIN + "–" + PASSWORD_MAX + " characters long");
        }
        if (users.existsByUsername(u)) {
            throw new DuplicateUserException("username", "Username '" + u + "' is already taken");
        }
        if (users.existsByEmail(e)) {
            throw new DuplicateUserException("email", "E-mail '" + e + "' is already registered");
        }
        String code = requireConfirmation ? UUID.randomUUID().toString() : null;
        User user = users.register(u, e, hasher.hash(rawPassword), User.ROLE_USER, !requireConfirmation, code);
        return new Registration(user, e, code);
    }

    /**
     * Комплексна лаба: обліковий запис адміністратора для продакшну. Пароль не зберігається в репозиторії —
     * web-шар передає його зі змінної середовища під час старту. Повторний виклик нічого не змінює.
     * @return true, якщо адміністратора створено; false, якщо користувач із таким іменем уже є
     */
    @Transactional
    public boolean createAdminIfMissing(String username, String email, String rawPassword) {
        String u = validUsername(username);
        if (users.existsByUsername(u)) {
            return false;
        }
        String e = validEmail(email);
        validPassword(rawPassword);
        if (users.existsByEmail(e)) {
            throw new DuplicateUserException("email", "E-mail '" + e + "' is already registered");
        }
        users.register(u, e, hasher.hash(rawPassword), User.ROLE_ADMIN, true, null);
        return true;
    }

    private static String validUsername(String username) {
        String u = username == null ? "" : username.strip();
        if (u.length() < USERNAME_MIN || u.length() > USERNAME_MAX) {
            throw new ValidationException("Username must be " + USERNAME_MIN + "–" + USERNAME_MAX + " characters long");
        }
        if (!USERNAME.matcher(u).matches()) {
            throw new ValidationException("Username may contain only letters, digits, '_', '.', '-'");
        }
        return u;
    }

    private static String validEmail(String email) {
        String e = email == null ? "" : email.strip().toLowerCase(Locale.ROOT);
        if (e.length() > EMAIL_MAX || !EMAIL.matcher(e).matches()) {
            throw new ValidationException("E-mail address is invalid");
        }
        return e;
    }

    private static void validPassword(String rawPassword) {
        if (rawPassword == null || rawPassword.length() < PASSWORD_MIN || rawPassword.length() > PASSWORD_MAX) {
            throw new ValidationException("Password must be " + PASSWORD_MIN + "–" + PASSWORD_MAX + " characters long");
        }
    }

    /** Лаб 9: підтвердження e-mail за одноразовим кодом. */
    @Transactional
    public User confirm(String code) {
        if (code == null || code.isBlank()) {
            throw new ValidationException("Confirmation code is required");
        }
        return users.confirm(code.strip())
                .orElseThrow(() -> new NotFoundException("Confirmation code is invalid or already used"));
    }
}
