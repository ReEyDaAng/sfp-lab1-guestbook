package ua.sumdu.bookcatalog.persistence;

import jakarta.annotation.PostConstruct;
import jakarta.annotation.PreDestroy;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import ua.sumdu.bookcatalog.core.error.RepositoryException;

import javax.sql.DataSource;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.time.Duration;
import java.time.Instant;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.time.temporal.ChronoUnit;

/**
 * Створює схему (якщо її ще немає) і заповнює каталог початковими даними.
 * Бін-компонент із методами життєвого циклу: Spring викликає {@link #initialize()} одразу після
 * створення біна та ін'єкції залежностей, а {@link #shutdown()} — під час закриття контексту.
 */
@Component
public class SchemaInitializer {

    private static final Logger log = LoggerFactory.getLogger(SchemaInitializer.class);

    private static final String[] DDL = {
            """
            CREATE TABLE IF NOT EXISTS books (
                id             BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
                title          VARCHAR(200) NOT NULL,
                author         VARCHAR(200) NOT NULL,
                published_year INT          NOT NULL
            )""",
            """
            CREATE TABLE IF NOT EXISTS comments (
                id         BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
                book_id    BIGINT        NOT NULL REFERENCES books (id) ON DELETE CASCADE,
                author     VARCHAR(64)   NOT NULL,
                text       VARCHAR(1000) NOT NULL,
                created_at TIMESTAMP WITH TIME ZONE NOT NULL
            )""",
            "CREATE INDEX IF NOT EXISTS idx_comments_book ON comments (book_id, created_at)"
    };

    private static final Object[][] BOOKS = {
            {"Кобзар", "Тарас Шевченко", 1840},
            {"Лісова пісня", "Леся Українка", 1911},
            {"Тіні забутих предків", "Михайло Коцюбинський", 1911},
            {"Захар Беркут", "Іван Франко", 1883},
            {"Чорна рада", "Пантелеймон Куліш", 1857},
            {"Земля", "Ольга Кобилянська", 1902},
            {"Місто", "Валер'ян Підмогильний", 1928},
            {"Тигролови", "Іван Багряний", 1944},
            {"Сад Гетсиманський", "Іван Багряний", 1950},
            {"Маруся Чурай", "Ліна Костенко", 1979},
            {"Design Patterns", "Erich Gamma et al.", 1994},
            {"Refactoring", "Martin Fowler", 1999},
            {"Patterns of Enterprise Application Architecture", "Martin Fowler", 2002},
            {"Domain-Driven Design", "Eric Evans", 2003},
            {"Java Concurrency in Practice", "Brian Goetz", 2006},
            {"Clean Code", "Robert C. Martin", 2008},
            {"Clean Architecture", "Robert C. Martin", 2017},
            {"Effective Java", "Joshua Bloch", 2018},
    };

    private final DataSource dataSource;
    private final boolean seedDemoData;

    /** Ін'єкція через конструктор: DataSource — бін автоконфігурації, прапорець — з application.yaml. */
    public SchemaInitializer(DataSource dataSource, @Value("${catalog.seed-demo-data:true}") boolean seedDemoData) {
        this.dataSource = dataSource;
        this.seedDemoData = seedDemoData;
    }

    @PostConstruct
    public void initialize() {
        try (Connection c = dataSource.getConnection()) {
            try (Statement st = c.createStatement()) {
                for (String ddl : DDL) st.execute(ddl);
            }
            if (!isEmpty(c)) {
                log.info("@PostConstruct: schema is up to date");
            } else if (seedDemoData) {
                seed(c);
                log.info("@PostConstruct: schema created and seeded with {} books", BOOKS.length);
            } else {
                log.info("@PostConstruct: schema created, demo data disabled (catalog.seed-demo-data=false)");
            }
        } catch (SQLException e) {
            throw new RepositoryException("Cannot initialize database schema", e);
        }
    }

    @PreDestroy
    public void shutdown() {
        log.info("@PreDestroy: application context is closing, schema initializer released");
    }

    private static boolean isEmpty(Connection c) throws SQLException {
        try (Statement st = c.createStatement(); ResultSet rs = st.executeQuery("SELECT COUNT(*) FROM books")) {
            rs.next();
            return rs.getLong(1) == 0;
        }
    }

    private static void seed(Connection c) throws SQLException {
        try (PreparedStatement ps = c.prepareStatement(
                "INSERT INTO books (title, author, published_year) VALUES (?, ?, ?)")) {
            for (Object[] b : BOOKS) {
                ps.setString(1, (String) b[0]);
                ps.setString(2, (String) b[1]);
                ps.setInt(3, (Integer) b[2]);
                ps.addBatch();
            }
            ps.executeBatch();
        }
        // Відгук, старший за 24 години, — щоб можна було продемонструвати бізнес-правило (409)
        Instant now = Instant.now().truncatedTo(ChronoUnit.SECONDS);
        try (PreparedStatement ps = c.prepareStatement(
                "INSERT INTO comments (book_id, author, text, created_at) VALUES (?, ?, ?, ?)")) {
            ps.setLong(1, 1);
            ps.setString(2, "Бібліотекар");
            ps.setString(3, "Перший відгук у каталозі: додано під час створення бази.");
            ps.setObject(4, OffsetDateTime.ofInstant(now.minus(Duration.ofDays(3)), ZoneOffset.UTC));
            ps.executeUpdate();
        }
    }
}
