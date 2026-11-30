package ua.sumdu.bookcatalog.web.api;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.security.core.Authentication;
import ua.sumdu.bookcatalog.core.model.Book;
import ua.sumdu.bookcatalog.core.model.BookDetails;
import ua.sumdu.bookcatalog.core.model.Comment;
import ua.sumdu.bookcatalog.core.page.Page;
import ua.sumdu.bookcatalog.core.page.PageRequest;
import ua.sumdu.bookcatalog.core.service.CatalogService;
import ua.sumdu.bookcatalog.core.service.CommentService;
import ua.sumdu.bookcatalog.web.ApiModels;
import ua.sumdu.bookcatalog.web.ApiModels.BookPageView;
import ua.sumdu.bookcatalog.web.ApiModels.CommentRequest;
import ua.sumdu.bookcatalog.web.ApiModels.CommentView;
import ua.sumdu.bookcatalog.web.config.CatalogProperties;
import ua.sumdu.bookcatalog.web.security.Actors;

import java.net.URI;
import java.time.Duration;
import java.time.Instant;

/**
 * REST API каталогу для зовнішніх клієнтів (лаб 6: перенесено на /api/books, HTML-сторінки — у ui.BooksPageController). Маршрути — анотації @RequestMapping/@GetMapping/…,
 * параметри — @PathVariable/@RequestParam/@RequestBody, JSON — через HttpMessageConverter (Jackson).
 * Ін'єкція через конструктор: Spring передає біни сервісів і налаштувань; поля final,
 * тож контролер неможливо створити без залежностей, а в тестах їх легко передати вручну.
 */
@RestController
@RequestMapping(value = "/api/books", produces = MediaType.APPLICATION_JSON_VALUE)
public class BooksApiController {

    private static final Logger log = LoggerFactory.getLogger(BooksApiController.class);

    private final CatalogService catalog;
    private final CommentService comments;
    private final CatalogProperties props;

    public BooksApiController(CatalogService catalog, CommentService comments, CatalogProperties props) {
        this.catalog = catalog;
        this.comments = comments;
        this.props = props;
    }

    /** GET /books?q=&page=&size=&sort= — розмір сторінки за замовчуванням береться з catalog.default-page-size. */
    @GetMapping
    public Page<Book> list(@RequestParam(required = false) String q,
                           @RequestParam(required = false) Integer page,
                           @RequestParam(required = false) Integer size,
                           @RequestParam(required = false) String sort) {
        int pageSize = size != null ? size : props.defaultPageSize();
        return catalog.search(q, PageRequest.of(page, pageSize, sort));
    }

    /** GET /api/books/{id}: книга з коментарями. */
    @GetMapping("/{id}")
    public ResponseEntity<BookPageView> book(@PathVariable long id) {
        BookDetails details = catalog.getBook(id);
        var views = details.comments().stream().map(c -> ApiModels.view(c, comments)).toList();
        return ResponseEntity.ok().header("Vary", "Accept").body(new BookPageView(details.book(), views));
    }

    /** Лаб 8: DELETE /api/books/{id} → 204; відгуки книги видаляються каскадно (CascadeType.ALL). */
    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deleteBook(@PathVariable long id) {
        catalog.deleteBook(id);
        log.info("Book deleted: id={} (comments removed by cascade)", id);
        return ResponseEntity.noContent().build();
    }

    /** POST /books/{id}/comments, тіло JSON → 201 + Location. */
    @PostMapping(value = "/{id}/comments", consumes = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<CommentView> addComment(@PathVariable long id, @RequestBody CommentRequest body,
                                                  Authentication auth) {
        Comment c = comments.add(id, auth.getName(), body.text());   // лаб 9: автор — з облікових даних
        log.info("Comment created: id={}, bookId={}, author='{}', length={}",
                c.id(), c.bookId(), c.author(), c.text().length());
        return ResponseEntity.created(URI.create("/api/books/" + id + "/comments/" + c.id()))
                .body(ApiModels.view(c, comments));
    }

    /** DELETE /books/{id}/comments/{commentId} → 204, або 409 після закінчення вікна видалення. */
    @DeleteMapping("/{id}/comments/{commentId}")
    public ResponseEntity<Void> deleteComment(@PathVariable long id, @PathVariable long commentId, Authentication auth) {
        Comment c = comments.delete(id, commentId, Actors.of(auth));
        log.info("Comment deleted: id={}, bookId={}, author='{}', ageMinutes={}",
                c.id(), c.bookId(), c.author(), Duration.between(c.createdAt(), Instant.now()).toMinutes());
        return ResponseEntity.noContent().build();
    }
}
