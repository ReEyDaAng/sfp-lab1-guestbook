package ua.sumdu.bookcatalog.web.support;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.stereotype.Component;
import ua.sumdu.bookcatalog.core.service.UserService;
import ua.sumdu.bookcatalog.web.config.AdminProperties;

/**
 * Комплексна лаба: після старту (Flyway уже застосував міграції) створює адміністратора
 * зі змінних середовища APP_ADMIN_USERNAME / APP_ADMIN_EMAIL / APP_ADMIN_PASSWORD.
 * Пароль хешується BCrypt (порт PasswordHasher) і ніде не записується в журнал.
 */
@Component
public class AdminAccountInitializer implements ApplicationRunner {

    private static final Logger log = LoggerFactory.getLogger(AdminAccountInitializer.class);

    private final UserService users;
    private final AdminProperties admin;

    public AdminAccountInitializer(UserService users, AdminProperties admin) {
        this.users = users;
        this.admin = admin;
    }

    @Override
    public void run(ApplicationArguments args) {
        if (!admin.configured()) {
            log.info("APP_ADMIN_PASSWORD is not set: administrator account is not created");
            return;
        }
        boolean created = users.createAdminIfMissing(admin.username(), admin.email(), admin.password());
        log.info(created ? "Administrator '{}' created from APP_ADMIN_* environment variables"
                : "Administrator '{}' already exists, password unchanged", admin.username());
    }
}
