package ua.sumdu.bookcatalog.web.config;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.crypto.password.PasswordEncoder;
import ua.sumdu.bookcatalog.core.port.CatalogRepositoryPort;
import ua.sumdu.bookcatalog.core.port.CommentRepositoryPort;
import ua.sumdu.bookcatalog.core.port.UserRepositoryPort;
import ua.sumdu.bookcatalog.core.service.CatalogService;
import ua.sumdu.bookcatalog.core.service.CommentService;
import ua.sumdu.bookcatalog.core.service.UserService;

import java.time.Clock;

/**
 * Реєстрація доменних сервісів як бінів.
 * Класи core не мають жодної анотації Spring (домен лишається незалежним від фреймворку),
 * тому біни для них оголошуються методами {@code @Bean} тут, у web-шарі.
 * Параметри методів — це ін'єкція залежностей: Spring передає готові біни портів (з persistence),
 * годинника і налаштувань.
 */
@Configuration   // лаб 10: перейменовано з DomainConfig (ServiceConfig за методичкою)
public class ServiceConfig {

    private static final Logger log = LoggerFactory.getLogger(ServiceConfig.class);

    /** Кастомний бін: системний годинник UTC (у тестах його можна підмінити фіксованим). */
    @Bean
    public Clock clock() {
        return Clock.systemUTC();
    }

    @Bean
    public CatalogService catalogService(CatalogRepositoryPort books, CommentRepositoryPort comments) {
        return new CatalogService(books, comments);
    }

    @Bean
    public CommentService commentService(CatalogRepositoryPort books, CommentRepositoryPort comments,
                                         UserRepositoryPort users, Clock clock, CatalogProperties props) {
        log.info("CommentService: delete window = {}, banned words = {} (catalog.comments.*)",
                props.comments().deleteWindow(), props.comments().bannedWords());
        return new CommentService(books, comments, users, clock, props.comments().deleteWindow(),
                java.util.Set.copyOf(props.comments().bannedWords()));
    }

    /**
     * Лаб 8: сервіс користувачів (порт UserRepositoryPort реалізує JpaUserRepository).
     * Лаб 9: порт PasswordHasher реалізовано методом BCryptPasswordEncoder.encode.
     */
    @Bean
    public UserService userService(UserRepositoryPort users, PasswordEncoder passwordEncoder) {
        return new UserService(users, passwordEncoder::encode);
    }
}
