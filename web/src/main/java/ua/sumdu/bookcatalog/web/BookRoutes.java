package ua.sumdu.bookcatalog.web;

import io.javalin.http.Context;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import ua.sumdu.bookcatalog.core.model.BookDetails;
import ua.sumdu.bookcatalog.core.model.Comment;
import ua.sumdu.bookcatalog.core.page.PageRequest;
import ua.sumdu.bookcatalog.core.service.CatalogService;
import ua.sumdu.bookcatalog.core.service.CommentService;
import ua.sumdu.bookcatalog.web.ApiModels.BookPageView;
import ua.sumdu.bookcatalog.web.ApiModels.CommentRequest;
import ua.sumdu.bookcatalog.web.ApiModels.CommentView;

import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.time.Instant;
import java.util.List;

/**
 * Обробники маршрутів Javalin. Кожен метод — це {@code io.javalin.http.Handler}: отримує Context,
 * з якого читає параметри й тіло запиту і в який записує статус, заголовки та відповідь.
 * Помилки не перехоплюються тут: їх обробляють централізовані app.exception() у JavalinBookApp.
 */
public class BookRoutes {

    private static final Logger log = LoggerFactory.getLogger(BookRoutes.class);
    private static final String JSON_UTF8 = "application/json;charset=UTF-8";

    private final CatalogService catalog;
    private final CommentService comments;
    private final String bookPageHtml;

    public BookRoutes(CatalogService catalog, CommentService comments) {
        this.catalog = catalog;
        this.comments = comments;
        this.bookPageHtml = readClasspath("/public/book.html");
    }

    /** GET /books?q=&page=&size=&sort= */
    public void listBooks(Context ctx) {
        // queryParamAsClass перетворює рядок на Integer; "abc" → io.javalin.validation.ValidationException → 400
        Integer page = ctx.queryParamAsClass("page", Integer.class).allowNullable().get();
        Integer size = ctx.queryParamAsClass("size", Integer.class).allowNullable().get();
        PageRequest request = PageRequest.of(page, size, ctx.queryParam("sort"));
        json(ctx, 200, catalog.search(ctx.queryParam("q"), request));
    }

    /** GET /books/{id} — JSON для API, HTML-сторінка для браузера (Accept: text/html). */
    public void showBook(Context ctx) {
        long id = positiveId(ctx, "id");
        BookDetails details = catalog.getBook(id); // 404 ще до віддачі HTML
        ctx.header("Vary", "Accept");
        String accept = ctx.header("Accept");
        if (accept != null && accept.contains("text/html")) {
            ctx.html(bookPageHtml);
            return;
        }
        List<CommentView> views = details.comments().stream().map(c -> ApiModels.view(c, comments)).toList();
        json(ctx, 200, new BookPageView(details.book(), views));
    }

    /** POST /books/{id}/comments, тіло JSON {author, text} → 201 + Location. */
    public void addComment(Context ctx) {
        long bookId = positiveId(ctx, "id");
        String contentType = ctx.contentType();
        if (contentType == null || !contentType.toLowerCase().startsWith("application/json")) {
            throw new HttpException(415, "Content-Type must be application/json");
        }
        CommentRequest body = ctx.bodyAsClass(CommentRequest.class); // зламаний JSON → виняток Jackson → 400
        Comment c = comments.add(bookId, body.author(), body.text());
        log.info("Comment created: id={}, bookId={}, author='{}', length={}",
                c.id(), c.bookId(), c.author(), c.text().length());
        ctx.header("Location", "/books/" + bookId + "/comments/" + c.id());
        json(ctx, 201, ApiModels.view(c, comments));
    }

    /** DELETE /books/{id}/comments/{commentId} → 204 або 409 після 24 годин. */
    public void deleteComment(Context ctx) {
        long bookId = positiveId(ctx, "id");
        long commentId = positiveId(ctx, "commentId");
        Comment c = comments.delete(bookId, commentId);
        log.info("Comment deleted: id={}, bookId={}, author='{}', ageMinutes={}",
                c.id(), c.bookId(), c.author(), Duration.between(c.createdAt(), Instant.now()).toMinutes());
        ctx.status(204);
    }

    // ---------- допоміжне ----------

    /** pathParamAsClass + check: перетворення типу і перевірка значення одним ланцюжком. */
    static long positiveId(Context ctx, String name) {
        return ctx.pathParamAsClass(name, Long.class)
                .check(v -> v > 0, "must be a positive integer")
                .get();
    }

    /** ctx.json() серіалізує через налаштований JsonMapper (Jackson + JavaTimeModule). */
    static void json(Context ctx, int status, Object body) {
        ctx.status(status).json(body).contentType(JSON_UTF8);
    }

    private static String readClasspath(String path) {
        try (InputStream in = BookRoutes.class.getResourceAsStream(path)) {
            if (in == null) throw new IllegalStateException("Resource " + path + " not found");
            return new String(in.readAllBytes(), StandardCharsets.UTF_8);
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }
}
