package ua.sumdu.bookcatalog.web;

import com.fasterxml.jackson.core.JacksonException;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import ua.sumdu.bookcatalog.core.error.ValidationException;
import ua.sumdu.bookcatalog.core.model.Book;
import ua.sumdu.bookcatalog.core.model.BookDetails;
import ua.sumdu.bookcatalog.core.model.Comment;
import ua.sumdu.bookcatalog.core.page.PageRequest;
import ua.sumdu.bookcatalog.core.service.CatalogService;
import ua.sumdu.bookcatalog.core.service.CommentService;

import java.io.IOException;
import java.time.Duration;
import java.time.Instant;
import java.util.Arrays;
import java.util.List;

/**
 * HTTP-контролер каталогу.
 * <pre>
 * GET    /books?q=&amp;page=&amp;size=&amp;sort=        список книг (JSON, сторінками)
 * GET    /books/{id}                           сторінка книги (HTML для браузера, JSON для API)
 * POST   /books/{id}/comments                  додати відгук (JSON) → 201
 * DELETE /books/{id}/comments/{commentId}      видалити відгук → 204 / 409 після 24 год
 * </pre>
 */
@WebServlet("/books/*")
public class BooksController extends HttpServlet {

    private static final Logger log = LoggerFactory.getLogger(BooksController.class);

    private CatalogService catalog;
    private CommentService comments;

    /** Тіло запиту на створення відгуку. */
    public record CommentRequest(String author, String text) {
    }

    /** Відгук у відповіді API: дані домену + чи можна його ще видалити. */
    public record CommentView(long id, long bookId, String author, String text, Instant createdAt,
                              Instant deletableUntil, boolean deletable) {
    }

    public record BookPageView(Book book, List<CommentView> comments) {
    }

    @Override
    public void init() {
        catalog = (CatalogService) getServletContext().getAttribute(CatalogService.class.getName());
        comments = (CommentService) getServletContext().getAttribute(CommentService.class.getName());
    }

    /** Єдина точка входу: маршрутизація за шляхом і методом + централізована обробка помилок. */
    @Override
    protected void service(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        try {
            route(req, resp);
        } catch (Exception e) {
            JsonResponses.error(req, resp, e);
        }
    }

    private void route(HttpServletRequest req, HttpServletResponse resp) throws IOException, ServletException {
        List<String> path = segments(req.getPathInfo());
        String method = req.getMethod();

        if (path.isEmpty()) {
            requireMethod(method, "GET");
            listBooks(req, resp);
        } else if (path.size() == 1) {
            requireMethod(method, "GET");
            showBook(req, resp, parseId(path.get(0), "Book id"));
        } else if (path.size() == 2 && path.get(1).equals("comments")) {
            requireMethod(method, "POST");
            addComment(req, resp, parseId(path.get(0), "Book id"));
        } else if (path.size() == 3 && path.get(1).equals("comments")) {
            requireMethod(method, "DELETE");
            deleteComment(resp, parseId(path.get(0), "Book id"), parseId(path.get(2), "Comment id"));
        } else {
            throw new HttpException(404, "Resource " + req.getRequestURI() + " not found");
        }
    }

    // GET /books
    private void listBooks(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        PageRequest page = PageRequest.of(
                parseInt(req.getParameter("page"), "page"),
                parseInt(req.getParameter("size"), "size"),
                req.getParameter("sort"));
        JsonResponses.write(resp, 200, catalog.search(req.getParameter("q"), page));
    }

    // GET /books/{id}
    private void showBook(HttpServletRequest req, HttpServletResponse resp, long id) throws IOException, ServletException {
        BookDetails details = catalog.getBook(id); // 404 ще до віддачі HTML
        // Одна адреса — два представлення, тож кеш браузера має розрізняти їх за Accept
        resp.setHeader("Vary", "Accept");
        if (wantsHtml(req)) {
            req.getRequestDispatcher("/book.html").forward(req, resp);
            return;
        }
        List<CommentView> views = details.comments().stream().map(this::view).toList();
        JsonResponses.write(resp, 200, new BookPageView(details.book(), views));
    }

    // POST /books/{id}/comments
    private void addComment(HttpServletRequest req, HttpServletResponse resp, long bookId) throws IOException {
        String contentType = req.getContentType();
        if (contentType == null || !contentType.toLowerCase().startsWith("application/json")) {
            throw new HttpException(415, "Content-Type must be application/json");
        }
        CommentRequest body;
        try {
            body = JsonResponses.MAPPER.readValue(req.getInputStream(), CommentRequest.class);
        } catch (JacksonException e) {
            throw new HttpException(400, "Malformed JSON body");
        }
        if (body == null) throw new HttpException(400, "Request body is empty");

        Comment c = comments.add(bookId, body.author(), body.text());
        log.info("Comment created: id={}, bookId={}, author='{}', length={}",
                c.id(), c.bookId(), c.author(), c.text().length());
        resp.setHeader("Location", "/books/" + bookId + "/comments/" + c.id());
        JsonResponses.write(resp, 201, view(c));
    }

    // DELETE /books/{id}/comments/{commentId}
    private void deleteComment(HttpServletResponse resp, long bookId, long commentId) {
        Comment c = comments.delete(bookId, commentId);
        log.info("Comment deleted: id={}, bookId={}, author='{}', ageMinutes={}",
                c.id(), c.bookId(), c.author(), Duration.between(c.createdAt(), Instant.now()).toMinutes());
        resp.setStatus(204);
    }

    private CommentView view(Comment c) {
        return new CommentView(c.id(), c.bookId(), c.author(), c.text(), c.createdAt(),
                comments.deletableUntil(c), comments.canDelete(c));
    }

    // ---------- розбір запиту ----------

    private static List<String> segments(String pathInfo) {
        if (pathInfo == null) return List.of();
        return Arrays.stream(pathInfo.split("/")).filter(s -> !s.isEmpty()).toList();
    }

    private static void requireMethod(String actual, String expected) {
        // HEAD = GET без тіла (тіло відкидає контейнер), тому дозволений усюди, де дозволений GET
        boolean headForGet = expected.equals("GET") && actual.equals("HEAD");
        if (!expected.equals(actual) && !headForGet) {
            throw new HttpException(405, "Method " + actual + " is not supported here, use " + expected);
        }
    }

    private static long parseId(String raw, String name) {
        try {
            long id = Long.parseLong(raw);
            if (id > 0) return id;
        } catch (NumberFormatException ignored) {
        }
        throw new ValidationException(name + " must be a positive integer, got '" + raw + "'");
    }

    private static Integer parseInt(String raw, String name) {
        if (raw == null || raw.isBlank()) return null;
        try {
            return Integer.valueOf(raw.trim());
        } catch (NumberFormatException e) {
            throw new ValidationException("Parameter '" + name + "' must be an integer, got '" + raw + "'");
        }
    }

    /** Браузер, що переходить за посиланням, просить text/html; fetch із UI просить application/json. */
    private static boolean wantsHtml(HttpServletRequest req) {
        String accept = req.getHeader("Accept");
        return accept != null && accept.contains("text/html");
    }
}
