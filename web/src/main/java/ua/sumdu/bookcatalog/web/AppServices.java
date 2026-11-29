package ua.sumdu.bookcatalog.web;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import ua.sumdu.bookcatalog.core.port.RepositoryProvider;
import ua.sumdu.bookcatalog.core.service.CatalogService;
import ua.sumdu.bookcatalog.core.service.CommentService;

import java.time.Clock;
import java.util.ServiceLoader;

/**
 * Граф сервісів застосунку. Спільний для обох точок входу: AppInit (сервлетний контейнер)
 * і JavalinBookApp (вбудований Jetty). Реалізацію портів знаходить ServiceLoader,
 * тому web, як і раніше, не імпортує жодного класу persistence.
 */
public record AppServices(CatalogService catalog, CommentService comments) {

    private static final Logger log = LoggerFactory.getLogger(AppServices.class);

    public static AppServices create() {
        RepositoryProvider provider = ServiceLoader.load(RepositoryProvider.class).findFirst()
                .orElseThrow(() -> new IllegalStateException("No RepositoryProvider implementation on classpath"));
        log.info("Repository provider: {}", provider.getClass().getName());
        return new AppServices(
                new CatalogService(provider.catalogRepository(), provider.commentRepository()),
                new CommentService(provider.catalogRepository(), provider.commentRepository(), Clock.systemUTC()));
    }
}
