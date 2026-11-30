package ua.sumdu.bookcatalog.web;

import ua.sumdu.bookcatalog.core.model.Book;
import ua.sumdu.bookcatalog.core.model.Comment;
import ua.sumdu.bookcatalog.core.service.CommentService;

import java.time.Instant;
import java.util.List;

/** DTO HTTP-рівня, спільні для сервлетної (BooksController) і Javalin-версії (BookRoutes). */
public final class ApiModels {

    private ApiModels() {
    }

    /** Тіло POST /books/{id}/comments. */
    public record CommentRequest(String text) {   // лаб 9: автор — автентифікований користувач
    }

    /** Тіло POST /comments: книга вказується в тілі. */
    public record NewCommentRequest(Long bookId, String text) {
    }

    /** Тіло PUT /comments/{id}. */
    public record CommentTextRequest(String text) {
    }

    /** Відгук у відповіді API: дані домену + чи можна його ще видалити. */
    public record CommentView(long id, long bookId, long userId, String author, String text, Instant createdAt,
                              Instant deletableUntil, boolean deletable) {
    }

    /** Відповідь GET /books/{id}: книга та її відгуки. */
    public record BookPageView(Book book, List<CommentView> comments) {
    }

    public static CommentView view(Comment c, CommentService comments) {
        return new CommentView(c.id(), c.bookId(), c.userId(), c.author(), c.text(), c.createdAt(),
                comments.deletableUntil(c), comments.canDelete(c));
    }
}
