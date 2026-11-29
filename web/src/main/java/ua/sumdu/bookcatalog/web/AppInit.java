package ua.sumdu.bookcatalog.web;

import jakarta.servlet.ServletContext;
import jakarta.servlet.ServletContextEvent;
import jakarta.servlet.ServletContextListener;
import jakarta.servlet.annotation.WebListener;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import ua.sumdu.bookcatalog.core.service.CatalogService;
import ua.sumdu.bookcatalog.core.service.CommentService;

/**
 * Точка входу сервлетної версії (лаб 2, mvn jetty:run): під час розгортання WAR
 * створює сервіси і кладе їх в атрибути ServletContext для BooksController.
 */
@WebListener
public class AppInit implements ServletContextListener {

    private static final Logger log = LoggerFactory.getLogger(AppInit.class);

    @Override
    public void contextInitialized(ServletContextEvent sce) {
        AppServices services = AppServices.create();
        ServletContext ctx = sce.getServletContext();
        ctx.setAttribute(CatalogService.class.getName(), services.catalog());
        ctx.setAttribute(CommentService.class.getName(), services.comments());
        log.info("Servlet application started");
    }

    @Override
    public void contextDestroyed(ServletContextEvent sce) {
        log.info("Application stopped");
    }
}
