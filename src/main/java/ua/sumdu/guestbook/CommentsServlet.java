package ua.sumdu.guestbook;

import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.sql.SQLException;
import java.util.Map;

/**
 * REST-ендпоїнт /comments.
 * GET  — JSON-масив відгуків (останні зверху), 200.
 * POST — додає відгук з полів форми author і text: 204 без тіла, 400 при помилці валідації, 500 при збої БД.
 */
@WebServlet("/comments")
public class CommentsServlet extends HttpServlet {

    private static final Logger log = LoggerFactory.getLogger(CommentsServlet.class);

    static final int AUTHOR_MAX = 64;
    static final int TEXT_MAX = 1000;

    private final CommentDao dao = new CommentDao();
    private final ObjectMapper mapper = new ObjectMapper();

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        try {
            var comments = dao.findAll();
            resp.setStatus(HttpServletResponse.SC_OK);
            resp.setContentType("application/json");
            resp.setCharacterEncoding("UTF-8");
            mapper.writeValue(resp.getOutputStream(), comments);
        } catch (SQLException e) {
            log.error("Failed to load comments", e);
            sendError(resp, HttpServletResponse.SC_INTERNAL_SERVER_ERROR, "Database error");
        }
    }

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        // Без цього кирилиця з форми (application/x-www-form-urlencoded) прочитається як ISO-8859-1
        req.setCharacterEncoding("UTF-8");
        String author = trim(req.getParameter("author"));
        String text = trim(req.getParameter("text"));

        String error = validate(author, text);
        if (error != null) {
            log.warn("Validation failed: {}", error);
            sendError(resp, HttpServletResponse.SC_BAD_REQUEST, error);
            return;
        }

        try {
            long id = dao.insert(author, text);
            log.info("New comment: id={}, author='{}', length={}", id, author, text.length());
            resp.setStatus(HttpServletResponse.SC_NO_CONTENT);
        } catch (SQLException e) {
            log.error("Failed to save comment", e);
            sendError(resp, HttpServletResponse.SC_INTERNAL_SERVER_ERROR, "Database error");
        }
    }

    static String validate(String author, String text) {
        if (author == null || author.isEmpty()) return "Field 'author' is required";
        if (author.length() > AUTHOR_MAX) return "Field 'author' must be at most " + AUTHOR_MAX + " characters";
        if (text == null || text.isEmpty()) return "Field 'text' is required";
        if (text.length() > TEXT_MAX) return "Field 'text' must be at most " + TEXT_MAX + " characters";
        return null;
    }

    private static String trim(String s) {
        return s == null ? null : s.strip();
    }

    private void sendError(HttpServletResponse resp, int status, String message) throws IOException {
        resp.setStatus(status);
        resp.setContentType("application/json");
        resp.setCharacterEncoding("UTF-8");
        mapper.writeValue(resp.getOutputStream(), Map.of("error", message));
    }
}
