package ua.sumdu.guestbook;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;

/** Доступ до таблиці comments через «чистий» JDBC. */
public class CommentDao {

    /** Усі відгуки, останні зверху. */
    public List<Comment> findAll() throws SQLException {
        String sql = "SELECT id, author, text, created_at FROM comments ORDER BY id DESC";
        try (Connection c = Db.getConnection();
             PreparedStatement ps = c.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            List<Comment> result = new ArrayList<>();
            while (rs.next()) {
                result.add(new Comment(
                        rs.getLong("id"),
                        rs.getString("author"),
                        rs.getString("text"),
                        rs.getTimestamp("created_at").toLocalDateTime().withNano(0).toString()));
            }
            return result;
        }
    }

    /** Додає відгук і повертає згенерований БД id. */
    public long insert(String author, String text) throws SQLException {
        String sql = "INSERT INTO comments (author, text) VALUES (?, ?)";
        try (Connection c = Db.getConnection();
             PreparedStatement ps = c.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setString(1, author);
            ps.setString(2, text);
            ps.executeUpdate();
            try (ResultSet keys = ps.getGeneratedKeys()) {
                keys.next();
                return keys.getLong(1);
            }
        }
    }
}
