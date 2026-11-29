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
import ua.sumdu.bookcatalog.core.error.ValidationException;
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

import java.net.URI;
import java.time.Duration;
import java.time.Instant;

/**
 * REST API каталогу (ті самі контракти, що в лаб 2–3).
 * Ін'єкція через конструктор: Spring передає біни сервісів і налаштувань; поля final,
 * тож контролер неможливо створити без залежностей, а в тестах їх легко передати вручну.
 */
@RestController
@RequestMapping(value = "/books", produces = MediaType.APPLICATION_JSON_VALUE)
public class BooksController {

    private static final Logger log = LoggerFactory.getLogger(BooksController.class);

    private final CatalogService catalog;
    private final CommentService comments;
    private final CatalogProperties props;

    public BooksController(CatalogService catalog, CommentService comments, CatalogProperties props) {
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

    /** GET /books/{id} з Accept: application/json; HTML-варіант обслуговує BookPageController. */
    @GetMapping("/{id}")
    public ResponseEntity<BookPageView> book(@PathVariable long id) {
        BookDetails details = catalog.getBook(positive(id, "Book id"));
        var views = details.comments().stream().map(c -> ApiModels.view(c, comments)).toList();
        return ResponseEntity.ok().header("Vary", "Accept").body(new BookPageView(details.book(), views));
    }

    /** POST /books/{id}/comments, тіло JSON → 201 + Location. */
    @PostMapping(value = "/{id}/comments", consumes = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<CommentView> addComment(@PathVariable long id, @RequestBody CommentRequest body) {
        Comment c = comments.add(positive(id, "Book id"), body.author(), body.text());
        log.info("Comment created: id={}, bookId={}, author='{}', length={}",
                c.id(), c.bookId(), c.author(), c.text().length());
        return ResponseEntity.created(URI.create("/books/" + id + "/comments/" + c.id()))
                .body(ApiModels.view(c, comments));
    }

    /** DELETE /books/{id}/comments/{commentId} → 204, або 409 після закінчення вікна видалення. */
    @DeleteMapping("/{id}/comments/{commentId}")
    public ResponseEntity<Void> deleteComment(@PathVariable long id, @PathVariable long commentId) {
        Comment c = comments.delete(positive(id, "Book id"), positive(commentId, "Comment id"));
        log.info("Comment deleted: id={}, bookId={}, author='{}', ageMinutes={}",
                c.id(), c.bookId(), c.author(), Duration.between(c.createdAt(), Instant.now()).toMinutes());
        return ResponseEntity.noContent().build();
    }

    static long positive(long id, String name) {
        if (id <= 0) throw new ValidationException(name + " must be a positive integer, got '" + id + "'");
        return id;
    }
}
