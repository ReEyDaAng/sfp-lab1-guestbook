package ua.sumdu.bookcatalog.core.service;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import ua.sumdu.bookcatalog.core.error.DuplicateUserException;
import ua.sumdu.bookcatalog.core.error.NotFoundException;
import ua.sumdu.bookcatalog.core.error.ValidationException;
import ua.sumdu.bookcatalog.core.model.Registration;
import ua.sumdu.bookcatalog.core.model.User;
import ua.sumdu.bookcatalog.core.model.UserAccount;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Лаб 9: реєстрація і підтвердження облікового запису (хешер — фейковий, без Spring Security). */
class UserServiceTest {

    private InMemoryRepositories repos;
    private UserService service;

    @BeforeEach
    void setUp() {
        repos = new InMemoryRepositories();
        service = new UserService(repos.userRepo, raw -> "hash:" + raw);
    }

    @Test
    void registerHashesPasswordAndAssignsUserRole() {
        Registration r = service.register(" olena ", " Olena@Example.COM ", "secret123", false);
        assertEquals("olena", r.user().username());
        assertEquals(User.ROLE_USER, r.user().role());
        assertFalse(r.needsConfirmation());
        UserAccount a = service.findAccount("olena").orElseThrow();
        assertEquals("hash:secret123", a.passwordHash());
        assertNotEquals("secret123", a.passwordHash());
        assertEquals("olena@example.com", a.email());
        assertTrue(a.canLogIn());
    }

    @Test
    void registrationWithConfirmationIsDisabledUntilConfirmed() {
        Registration r = service.register("andriy", "a@example.com", "secret123", true);
        assertTrue(r.needsConfirmation());
        assertFalse(service.findAccount("andriy").orElseThrow().canLogIn());
        assertEquals("andriy", service.confirm(r.confirmationCode()).username());
        assertTrue(service.findAccount("andriy").orElseThrow().canLogIn());
        assertThrows(NotFoundException.class, () -> service.confirm(r.confirmationCode()), "code is single-use");
        assertThrows(ValidationException.class, () -> service.confirm(" "));
    }

    @Test
    void registrationValidatesInput() {
        assertThrows(ValidationException.class, () -> service.register("ab", "a@b.cd", "secret123", false));
        assertThrows(ValidationException.class, () -> service.register("with space", "a@b.cd", "secret123", false));
        assertThrows(ValidationException.class, () -> service.register("olena", "not-an-email", "secret123", false));
        assertThrows(ValidationException.class, () -> service.register("olena", "a@b.cd", "short", false));
        assertThrows(ValidationException.class, () -> service.register("olena", "a@b.cd", "x".repeat(73), false));
    }

    @Test
    void usernameAndEmailMustBeUnique() {
        service.register("olena", "o@example.com", "secret123", false);
        var e1 = assertThrows(DuplicateUserException.class, () -> service.register("olena", "x@example.com", "secret123", false));
        assertEquals("username", e1.field());
        var e2 = assertThrows(DuplicateUserException.class, () -> service.register("maria", "O@example.com", "secret123", false));
        assertEquals("email", e2.field());
    }

    @Test
    void userWithoutPasswordCannotLogIn() {
        assertFalse(new UserAccount(1, "Бібліотекар", null, null, "ADMIN", true).canLogIn());
        assertNull(service.findAccount(null).orElse(null));
    }

    // ---------- Комплексна лаба ----------

    @Test
    void adminIsCreatedOnceFromEnvironment() {
        assertTrue(service.createAdminIfMissing("admin", "admin@example.com", "Prod_Secret_1"));
        UserAccount a = service.findAccount("admin").orElseThrow();
        assertEquals(User.ROLE_ADMIN, a.role());
        assertEquals("hash:Prod_Secret_1", a.passwordHash());
        assertTrue(a.canLogIn());
        assertFalse(service.createAdminIfMissing("admin", "admin@example.com", "Other_Secret_2"), "idempotent");
        assertEquals("hash:Prod_Secret_1", service.findAccount("admin").orElseThrow().passwordHash(), "password unchanged");
        assertThrows(ValidationException.class, () -> service.createAdminIfMissing("root", "root@example.com", "short"));
    }
}
