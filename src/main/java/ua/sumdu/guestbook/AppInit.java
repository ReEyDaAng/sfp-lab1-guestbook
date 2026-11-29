package ua.sumdu.guestbook;

import jakarta.servlet.ServletContextEvent;
import jakarta.servlet.ServletContextListener;
import jakarta.servlet.annotation.WebListener;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.sql.Connection;
import java.sql.SQLException;
import java.sql.Statement;

/**
 * Слухач життєвого циклу веб-додатку. Jetty викликає contextInitialized() один раз
 * під час розгортання, ще до обробки першого HTTP-запиту, тож таблиця гарантовано існує.
 */
@WebListener
public class AppInit implements ServletContextListener {

    private static final Logger log = LoggerFactory.getLogger(AppInit.class);

    private static final String DDL = """
            CREATE TABLE IF NOT EXISTS comments (
                id         BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
                author     VARCHAR(64)   NOT NULL,
                text       VARCHAR(1000) NOT NULL,
                created_at TIMESTAMP     DEFAULT CURRENT_TIMESTAMP NOT NULL
            )""";

    @Override
    public void contextInitialized(ServletContextEvent sce) {
        try (Connection c = Db.getConnection(); Statement st = c.createStatement()) {
            st.execute(DDL);
            log.info("Database ready: {}", Db.URL);
        } catch (SQLException e) {
            log.error("Database initialization failed", e);
            throw new IllegalStateException("Cannot initialize database", e);
        }
    }

    @Override
    public void contextDestroyed(ServletContextEvent sce) {
        log.info("Guestbook stopped");
    }
}
