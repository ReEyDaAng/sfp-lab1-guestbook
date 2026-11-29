package ua.sumdu.bookcatalog.persistence;

import ua.sumdu.bookcatalog.core.error.RepositoryException;
import ua.sumdu.bookcatalog.core.model.Comment;
import ua.sumdu.bookcatalog.core.port.CommentRepositoryPort;

import org.springframework.stereotype.Repository;

import javax.sql.DataSource;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.time.Instant;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/** Адаптер порту CommentRepositoryPort на JDBC/H2. @Repository — стереотип Spring: клас стає біном шару доступу до даних. */
@Repository
public class JdbcCommentRepository implements CommentRepositoryPort {

    private static final String COLUMNS = "id, book_id, author, text, created_at";

    private final DataSource dataSource;

    /** Ін'єкція через конструктор: DataSource (пул HikariCP) створює автоконфігурація Spring Boot. */
    public JdbcCommentRepository(DataSource dataSource) {
        this.dataSource = dataSource;
    }

    @Override
    public List<Comment> findByBookId(long bookId) {
        String sql = "SELECT " + COLUMNS + " FROM comments WHERE book_id = ? ORDER BY created_at DESC, id DESC";
        try (Connection c = dataSource.getConnection(); PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setLong(1, bookId);
            try (ResultSet rs = ps.executeQuery()) {
                List<Comment> result = new ArrayList<>();
                while (rs.next()) result.add(map(rs));
                return result;
            }
        } catch (SQLException e) {
            throw new RepositoryException("Failed to load comments of book " + bookId, e);
        }
    }

    @Override
    public Optional<Comment> findById(long id) {
        try (Connection c = dataSource.getConnection();
             PreparedStatement ps = c.prepareStatement("SELECT " + COLUMNS + " FROM comments WHERE id = ?")) {
            ps.setLong(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? Optional.of(map(rs)) : Optional.empty();
            }
        } catch (SQLException e) {
            throw new RepositoryException("Failed to load comment " + id, e);
        }
    }

    @Override
    public Comment add(long bookId, String author, String text, Instant createdAt) {
        String sql = "INSERT INTO comments (book_id, author, text, created_at) VALUES (?, ?, ?, ?)";
        try (Connection c = dataSource.getConnection(); PreparedStatement ps = c.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setLong(1, bookId);
            ps.setString(2, author);
            ps.setString(3, text);
            ps.setObject(4, OffsetDateTime.ofInstant(createdAt, ZoneOffset.UTC));
            ps.executeUpdate();
            try (ResultSet keys = ps.getGeneratedKeys()) {
                keys.next();
                return new Comment(keys.getLong(1), bookId, author, text, createdAt);
            }
        } catch (SQLException e) {
            throw new RepositoryException("Failed to save comment for book " + bookId, e);
        }
    }

    @Override
    public boolean updateText(long id, String text) {
        try (Connection c = dataSource.getConnection();
             PreparedStatement ps = c.prepareStatement("UPDATE comments SET text = ? WHERE id = ?")) {
            ps.setString(1, text);
            ps.setLong(2, id);
            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            throw new RepositoryException("Failed to update comment " + id, e);
        }
    }

    @Override
    public boolean delete(long id) {
        try (Connection c = dataSource.getConnection(); PreparedStatement ps = c.prepareStatement("DELETE FROM comments WHERE id = ?")) {
            ps.setLong(1, id);
            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            throw new RepositoryException("Failed to delete comment " + id, e);
        }
    }

    private static Comment map(ResultSet rs) throws SQLException {
        return new Comment(
                rs.getLong("id"),
                rs.getLong("book_id"),
                rs.getString("author"),
                rs.getString("text"),
                rs.getObject("created_at", OffsetDateTime.class).toInstant());
    }
}
