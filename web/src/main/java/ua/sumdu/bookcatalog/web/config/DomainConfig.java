package ua.sumdu.bookcatalog.web.config;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import ua.sumdu.bookcatalog.core.port.CatalogRepositoryPort;
import ua.sumdu.bookcatalog.core.port.CommentRepositoryPort;
import ua.sumdu.bookcatalog.core.service.CatalogService;
import ua.sumdu.bookcatalog.core.service.CommentService;

import java.time.Clock;

/**
 * Реєстрація доменних сервісів як бінів.
 * Класи core не мають жодної анотації Spring (домен лишається незалежним від фреймворку),
 * тому біни для них оголошуються методами {@code @Bean} тут, у web-шарі.
 * Параметри методів — це ін'єкція залежностей: Spring передає готові біни портів (з persistence),
 * годинника і налаштувань.
 */
@Configuration
public class DomainConfig {

    private static final Logger log = LoggerFactory.getLogger(DomainConfig.class);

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
                                         Clock clock, CatalogProperties props) {
        log.info("CommentService: delete window = {} (catalog.comments.delete-window)", props.comments().deleteWindow());
        return new CommentService(books, comments, clock, props.comments().deleteWindow());
    }
}
