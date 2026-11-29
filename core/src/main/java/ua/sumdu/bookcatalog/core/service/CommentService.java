package ua.sumdu.bookcatalog.core.service;

import ua.sumdu.bookcatalog.core.error.BusinessRuleViolationException;
import ua.sumdu.bookcatalog.core.error.NotFoundException;
import ua.sumdu.bookcatalog.core.error.ValidationException;
import ua.sumdu.bookcatalog.core.model.Comment;
import ua.sumdu.bookcatalog.core.port.CatalogRepositoryPort;
import ua.sumdu.bookcatalog.core.port.CommentRepositoryPort;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.List;

/**
 * Сценарії роботи з відгуками (CRUD) та їхні бізнес-правила:
 * обов'язкові поля й обмеження довжини, додатні ідентифікатори, відгук існує й належить книзі,
 * змінити чи видалити відгук можна лише протягом вікна після створення.
 */
public class CommentService {

    public static final int AUTHOR_MAX = 64;
    public static final int TEXT_MAX = 1000;
    /** Бізнес-правило: відгук можна видалити лише протягом вікна після створення (за замовчуванням 24 години). */
    public static final Duration DELETE_WINDOW = Duration.ofHours(24);

    private final CatalogRepositoryPort books;
    private final CommentRepositoryPort comments;
    private final Clock clock;
    private final Duration deleteWindow;

    /** Clock передається ззовні: у робочому коді — системний, у тестах — фіксований. */
    public CommentService(CatalogRepositoryPort books, CommentRepositoryPort comments, Clock clock) {
        this(books, comments, clock, DELETE_WINDOW);
    }

    /** Вікно видалення можна задати зовні (лаб 4: з application.yaml через @Bean у web-шарі). */
    public CommentService(CatalogRepositoryPort books, CommentRepositoryPort comments, Clock clock, Duration deleteWindow) {
        if (deleteWindow == null || deleteWindow.isNegative() || deleteWindow.isZero()) {
            throw new IllegalArgumentException("deleteWindow must be positive");
        }
        this.books = books;
        this.comments = comments;
        this.clock = clock;
        this.deleteWindow = deleteWindow;
    }

    // ---------- Create ----------

    public Comment add(long bookId, String author, String text) {
        ValidationException.requirePositiveId(bookId, "Book id");
        String a = validAuthor(author);
        String t = validText(text);
        requireBook(bookId);
        return comments.add(bookId, a, t, now());
    }

    // ---------- Read ----------

    public Comment get(long commentId) {
        ValidationException.requirePositiveId(commentId, "Comment id");
        return comments.findById(commentId)
                .orElseThrow(() -> new NotFoundException("Comment " + commentId + " not found"));
    }

    /** Відгуки книги, новіші зверху. */
    public List<Comment> listForBook(long bookId) {
        ValidationException.requirePositiveId(bookId, "Book id");
        requireBook(bookId);
        return comments.findByBookId(bookId);
    }

    // ---------- Update ----------

    /** Змінює текст відгуку; дозволено лише протягом того самого вікна, що й видалення. */
    public Comment editText(long commentId, String text) {
        String t = validText(text);
        Comment comment = get(commentId);
        requireWindow(comment, "edited");
        comments.updateText(commentId, t);
        return new Comment(comment.id(), comment.bookId(), comment.author(), t, comment.createdAt());
    }

    // ---------- Delete ----------

    /** Видаляє відгук і повертає його (для журналу). */
    public Comment delete(long commentId) {
        Comment comment = get(commentId);
        requireWindow(comment, "deleted");
        comments.delete(commentId);
        return comment;
    }

    /** Видалення через вкладений маршрут /books/{bookId}/comments/{commentId}: відгук має належати книзі. */
    public Comment delete(long bookId, long commentId) {
        ValidationException.requirePositiveId(bookId, "Book id");
        requireBook(bookId);
        Comment comment = get(commentId);
        if (comment.bookId() != bookId) {
            throw new NotFoundException("Comment " + commentId + " not found for book " + bookId);
        }
        return delete(commentId);
    }

    /** Чи діє ще вікно видалення: now < createdAt + 24h. */
    public boolean canDelete(Comment comment) {
        return now().isBefore(deletableUntil(comment));
    }

    public Instant deletableUntil(Comment comment) {
        return comment.createdAt().plus(deleteWindow);
    }

    public Duration deleteWindow() {
        return deleteWindow;
    }

    private void requireWindow(Comment comment, String action) {
        if (!canDelete(comment)) {
            throw new BusinessRuleViolationException("Comment " + comment.id() + " can be " + action
                    + " only within " + describe(deleteWindow) + " after creation");
        }
    }

    private static String validAuthor(String author) {
        String a = author == null ? "" : author.strip();
        if (a.isEmpty()) throw new ValidationException("Field 'author' is required");
        if (a.length() > AUTHOR_MAX) throw new ValidationException("Field 'author' must be at most " + AUTHOR_MAX + " characters");
        return a;
    }

    private static String validText(String text) {
        String t = text == null ? "" : text.strip();
        if (t.isEmpty()) throw new ValidationException("Field 'text' is required");
        if (t.length() > TEXT_MAX) throw new ValidationException("Field 'text' must be at most " + TEXT_MAX + " characters");
        return t;
    }

    /** 24h → "24 hours", 90m → "90 minutes". */
    private static String describe(Duration d) {
        return d.toMinutes() % 60 == 0 ? d.toHours() + " hours" : d.toMinutes() + " minutes";
    }

    private void requireBook(long bookId) {
        if (books.findById(bookId).isEmpty()) {
            throw new NotFoundException("Book " + bookId + " not found");
        }
    }

    private Instant now() {
        return clock.instant().truncatedTo(ChronoUnit.SECONDS);
    }
}
