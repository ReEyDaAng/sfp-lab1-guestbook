package ua.sumdu.bookcatalog.web.api;

import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import ua.sumdu.bookcatalog.core.service.CommentService;
import ua.sumdu.bookcatalog.web.security.Actors;

import java.time.Instant;

/**
 * Лаб 10: видалення відгуку параметрами форми / HTTP-запиту.
 * Контролер не містить жодної перевірки: валідацію й бізнес-правила виконує CommentService (core),
 * а його винятки перетворює на HTTP-відповіді GlobalApiExceptionHandler.
 * <pre>POST /comments/delete  bookId=1&amp;commentId=2&amp;createdAt=2026-11-30T10:00:00Z  →  204 | 400 | 403 | 404</pre>
 */
@RestController
@RequestMapping(value = "/comments", produces = MediaType.APPLICATION_JSON_VALUE)
public class CommentsController {

    private final CommentService commentService;

    public CommentsController(CommentService commentService) {
        this.commentService = commentService;
    }

    /** Параметри приймаються з тіла форми (application/x-www-form-urlencoded) або з рядка запиту. */
    @PostMapping("/delete")
    public ResponseEntity<Void> delete(@RequestParam long bookId,
                                       @RequestParam long commentId,
                                       @RequestParam(required = false) Instant createdAt,   // ISO-8601, напр. 2026-11-30T10:00:00Z
                                       Authentication auth) {
        commentService.delete(bookId, commentId, createdAt, Actors.of(auth));
        return ResponseEntity.noContent().build();
    }
}
