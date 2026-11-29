package ua.sumdu.bookcatalog.persistence;

import ua.sumdu.bookcatalog.core.error.RepositoryException;
import ua.sumdu.bookcatalog.core.model.Book;
import ua.sumdu.bookcatalog.core.page.Page;
import ua.sumdu.bookcatalog.core.page.PageRequest;
import ua.sumdu.bookcatalog.core.port.CatalogRepositoryPort;

import org.springframework.stereotype.Repository;

import javax.sql.DataSource;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Optional;

/** Адаптер порту CatalogRepositoryPort на JDBC/H2. @Repository — стереотип Spring: клас стає біном шару доступу до даних. */
@Repository
public class JdbcCatalogRepository implements CatalogRepositoryPort {

    private static final String COLUMNS = "id, title, author, published_year";
    private static final String SEARCH_WHERE = " WHERE LOWER(title) LIKE ? ESCAPE '\\' OR LOWER(author) LIKE ? ESCAPE '\\'";

    private final DataSource dataSource;

    /** Ін'єкція через конструктор: DataSource (пул HikariCP) створює автоконфігурація Spring Boot. */
    public JdbcCatalogRepository(DataSource dataSource) {
        this.dataSource = dataSource;
    }

    @Override
    public Page<Book> search(String query, PageRequest request) {
        String where = query == null ? "" : SEARCH_WHERE;
        String pattern = query == null ? null : "%" + escapeLike(query.toLowerCase(Locale.ROOT)) + "%";
        // Назву колонки в ORDER BY не можна передати параметром, тому беремо її з білого списку (enum → константа)
        String orderBy = " ORDER BY " + column(request) + (request.ascending() ? " ASC" : " DESC") + ", id";
        String select = "SELECT " + COLUMNS + " FROM books" + where + orderBy + " LIMIT ? OFFSET ?";
        String count = "SELECT COUNT(*) FROM books" + where;

        try (Connection c = dataSource.getConnection()) {
            long total;
            try (PreparedStatement ps = c.prepareStatement(count)) {
                bindPattern(ps, pattern);
                try (ResultSet rs = ps.executeQuery()) {
                    rs.next();
                    total = rs.getLong(1);
                }
            }
            List<Book> items = new ArrayList<>();
            try (PreparedStatement ps = c.prepareStatement(select)) {
                int i = bindPattern(ps, pattern);
                ps.setInt(i++, request.size());
                ps.setLong(i, request.offset());
                try (ResultSet rs = ps.executeQuery()) {
                    while (rs.next()) items.add(map(rs));
                }
            }
            return Page.of(items, request, total);
        } catch (SQLException e) {
            throw new RepositoryException("Failed to search books", e);
        }
    }

    @Override
    public Optional<Book> findById(long id) {
        try (Connection c = dataSource.getConnection();
             PreparedStatement ps = c.prepareStatement("SELECT " + COLUMNS + " FROM books WHERE id = ?")) {
            ps.setLong(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? Optional.of(map(rs)) : Optional.empty();
            }
        } catch (SQLException e) {
            throw new RepositoryException("Failed to load book " + id, e);
        }
    }

    @Override
    public Book add(String title, String author, int year) {
        String sql = "INSERT INTO books (title, author, published_year) VALUES (?, ?, ?)";
        try (Connection c = dataSource.getConnection();
             PreparedStatement ps = c.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setString(1, title);
            ps.setString(2, author);
            ps.setInt(3, year);
            ps.executeUpdate();
            try (ResultSet keys = ps.getGeneratedKeys()) {
                keys.next();
                return new Book(keys.getLong(1), title, author, year);
            }
        } catch (SQLException e) {
            throw new RepositoryException("Failed to add book", e);
        }
    }

    private static int bindPattern(PreparedStatement ps, String pattern) throws SQLException {
        if (pattern == null) return 1;
        ps.setString(1, pattern);
        ps.setString(2, pattern);
        return 3;
    }

    private static String column(PageRequest request) {
        return switch (request.sortField()) {
            case TITLE -> "title";
            case AUTHOR -> "author";
            case YEAR -> "published_year";
        };
    }

    /** Екранує символи шаблону LIKE, щоб «%» чи «_» у запиті шукались буквально. */
    static String escapeLike(String s) {
        return s.replace("\\", "\\\\").replace("%", "\\%").replace("_", "\\_");
    }

    private static Book map(ResultSet rs) throws SQLException {
        return new Book(rs.getLong("id"), rs.getString("title"), rs.getString("author"), rs.getInt("published_year"));
    }
}
