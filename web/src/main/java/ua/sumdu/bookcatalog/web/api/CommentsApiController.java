package ua.sumdu.bookcatalog.web.api;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.security.core.Authentication;
import ua.sumdu.bookcatalog.core.error.ValidationException;
import ua.sumdu.bookcatalog.core.model.Comment;
import ua.sumdu.bookcatalog.core.service.CommentService;
import ua.sumdu.bookcatalog.web.ApiModels;
import ua.sumdu.bookcatalog.web.ApiModels.CommentTextRequest;
import ua.sumdu.bookcatalog.web.ApiModels.CommentView;
import ua.sumdu.bookcatalog.web.ApiModels.NewCommentRequest;
import ua.sumdu.bookcatalog.web.security.Actors;

import java.net.URI;
import java.time.Duration;
import java.time.Instant;
import java.util.List;

/**
 * CRUD відгуків як окремого ресурсу (замість CommentsServlet).
 * <pre>
 * POST   /comments            {bookId, author, text} → 201 + Location
 * GET    /comments?bookId=1   відгуки книги
 * GET    /comments/{id}       один відгук
 * PUT    /comments/{id}       {text} → 200 (лише протягом вікна редагування)
 * DELETE /comments/{id}       → 204 (лише протягом вікна видалення)
 * </pre>
 * Контролер лише перетворює HTTP ↔ виклики CommentService; правила — у core.
 */
@RestController
@RequestMapping(value = "/api/comments", produces = MediaType.APPLICATION_JSON_VALUE)
public class CommentsApiController {

    private static final Logger log = LoggerFactory.getLogger(CommentsApiController.class);

    private final CommentService comments;

    public CommentsApiController(CommentService comments) {
        this.comments = comments;
    }

    @PostMapping(consumes = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<CommentView> create(@RequestBody NewCommentRequest body, Authentication auth) {
        if (body.bookId() == null) throw new ValidationException("Field 'bookId' is required");
        Comment c = comments.add(body.bookId(), auth.getName(), body.text());
        log.info("Comment created: id={}, bookId={}, author='{}', length={}",
                c.id(), c.bookId(), c.author(), c.text().length());
        return ResponseEntity.created(URI.create("/api/comments/" + c.id())).body(ApiModels.view(c, comments));
    }

    @GetMapping
    public List<CommentView> listForBook(@RequestParam long bookId) {
        return comments.listForBook(bookId).stream().map(c -> ApiModels.view(c, comments)).toList();
    }

    @GetMapping("/{id}")
    public CommentView get(@PathVariable long id) {
        return ApiModels.view(comments.get(id), comments);
    }

    @PutMapping(value = "/{id}", consumes = MediaType.APPLICATION_JSON_VALUE)
    public CommentView update(@PathVariable long id, @RequestBody CommentTextRequest body, Authentication auth) {
        Comment c = comments.editText(id, body.text(), Actors.of(auth));
        log.info("Comment updated: id={}, bookId={}, length={}", c.id(), c.bookId(), c.text().length());
        return ApiModels.view(c, comments);
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@PathVariable long id, Authentication auth) {
        Comment c = comments.delete(id, Actors.of(auth));
        log.info("Comment deleted: id={}, bookId={}, author='{}', ageMinutes={}",
                c.id(), c.bookId(), c.author(), Duration.between(c.createdAt(), Instant.now()).toMinutes());
        return ResponseEntity.noContent().build();
    }
}
