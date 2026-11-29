package ua.sumdu.bookcatalog.web;

import jakarta.servlet.ServletContext;
import jakarta.servlet.ServletContextEvent;
import jakarta.servlet.ServletContextListener;
import jakarta.servlet.annotation.WebListener;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import ua.sumdu.bookcatalog.core.port.RepositoryProvider;
import ua.sumdu.bookcatalog.core.service.CatalogService;
import ua.sumdu.bookcatalog.core.service.CommentService;

import java.time.Clock;
import java.util.ServiceLoader;

/**
 * Композиційний корінь застосунку: збирає граф об'єктів під час старту.
 * Реалізацію портів знаходимо через ServiceLoader, тож web не імпортує жодного класу persistence.
 */
@WebListener
public class AppInit implements ServletContextListener {

    private static final Logger log = LoggerFactory.getLogger(AppInit.class);

    @Override
    public void contextInitialized(ServletContextEvent sce) {
        RepositoryProvider provider = ServiceLoader.load(RepositoryProvider.class).findFirst()
                .orElseThrow(() -> new IllegalStateException("No RepositoryProvider implementation on classpath"));

        var catalog = new CatalogService(provider.catalogRepository(), provider.commentRepository());
        var comments = new CommentService(provider.catalogRepository(), provider.commentRepository(), Clock.systemUTC());

        ServletContext ctx = sce.getServletContext();
        ctx.setAttribute(CatalogService.class.getName(), catalog);
        ctx.setAttribute(CommentService.class.getName(), comments);
        log.info("Application started, repository provider: {}", provider.getClass().getName());
    }

    @Override
    public void contextDestroyed(ServletContextEvent sce) {
        log.info("Application stopped");
    }
}
