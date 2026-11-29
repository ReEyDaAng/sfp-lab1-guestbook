package ua.sumdu.bookcatalog.persistence;

import org.h2.jdbcx.JdbcConnectionPool;

import java.sql.Connection;
import java.sql.SQLException;

/**
 * Видає JDBC-з'єднання до H2 з пулу. Пул тримає з'єднання відкритими, тому файл бази
 * не відкривається й не закривається на кожен запит (з DriverManager це коштувало 1–2 с).
 */
public class JdbcConnectionFactory {

    private final String url;
    private final JdbcConnectionPool pool;

    public JdbcConnectionFactory(String url) {
        this.url = url;
        this.pool = JdbcConnectionPool.create(url, "sa", "");
    }

    /** Повертає з'єднання з пулу; close() на ньому повертає його назад у пул. */
    public Connection open() throws SQLException {
        return pool.getConnection();
    }

    public String url() {
        return url;
    }
}
