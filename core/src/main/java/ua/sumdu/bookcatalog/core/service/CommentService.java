package ua.sumdu.bookcatalog.core.service;

import ua.sumdu.bookcatalog.core.error.BookNotFoundException;
import ua.sumdu.bookcatalog.core.error.BusinessRuleViolationException;
import ua.sumdu.bookcatalog.core.error.CommentTooOldException;
import ua.sumdu.bookcatalog.core.error.InappropriateCommentException;
import ua.sumdu.bookcatalog.core.error.InvalidCommentDeleteException;
import ua.sumdu.bookcatalog.core.error.ForbiddenException;
import ua.sumdu.bookcatalog.core.error.NotFoundException;
import ua.sumdu.bookcatalog.core.error.ValidationException;
import ua.sumdu.bookcatalog.core.model.Actor;
import ua.sumdu.bookcatalog.core.model.Comment;
import ua.sumdu.bookcatalog.core.model.CommentWithBook;
import ua.sumdu.bookcatalog.core.model.User;
import ua.sumdu.bookcatalog.core.port.CatalogRepositoryPort;
import ua.sumdu.bookcatalog.core.port.CommentRepositoryPort;
import ua.sumdu.bookcatalog.core.port.UserRepositoryPort;

import jakarta.transaction.Transactional;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Locale;
import java.util.Set;

/**
 * Сценарії роботи з відгуками (CRUD) та їхні бізнес-правила:
 * обов'язкові поля й обмеження довжини, додатні ідентифікатори, відгук існує й належить книзі,
 * змінити чи видалити відгук можна лише протягом вікна після створення.
 * <p>
 * Лаб 8: операції, що змінюють дані, позначено {@code jakarta.transaction.Transactional} — стандартною
 * анотацією Jakarta EE. Spring (бін створюється в DomainConfig) обгортає сервіс транзакційним проксі,
 * тож кілька звернень до портів виконуються атомарно, а core не залежить ні від Spring, ні від JPA.
 */
public class CommentService {

    public static final int AUTHOR_MAX = 64;
    public static final int TEXT_MAX = 1000;
    /** Бізнес-правило: відгук можна видалити лише протягом вікна після створення (за замовчуванням 24 години). */
    public static final Duration DELETE_WINDOW = Duration.ofHours(24);

    private final CatalogRepositoryPort books;
    private final CommentRepositoryPort comments;
    private final UserRepositoryPort users;
    private final Clock clock;
    private final Duration deleteWindow;
    /** Лаб 10: слова, з якими відгук не приймається (catalog.comments.banned-words), у нижньому регістрі. */
    private final Set<String> bannedWords;

    /** Clock передається ззовні: у робочому коді — системний, у тестах — фіксований. */
    public CommentService(CatalogRepositoryPort books, CommentRepositoryPort comments, UserRepositoryPort users, Clock clock) {
        this(books, comments, users, clock, DELETE_WINDOW);
    }

    /** Вікно видалення можна задати зовні (лаб 4: з application.yaml через @Bean у web-шарі). */
    public CommentService(CatalogRepositoryPort books, CommentRepositoryPort comments, UserRepositoryPort users,
                          Clock clock, Duration deleteWindow) {
        this(books, comments, users, clock, deleteWindow, Set.of());
    }

    /** Лаб 10: + список заборонених слів. */
    public CommentService(CatalogRepositoryPort books, CommentRepositoryPort comments, UserRepositoryPort users,
                          Clock clock, Duration deleteWindow, Set<String> bannedWords) {
        if (deleteWindow == null || deleteWindow.isNegative() || deleteWindow.isZero()) {
            throw new IllegalArgumentException("deleteWindow must be positive");
        }
        this.books = books;
        this.comments = comments;
        this.users = users;
        this.clock = clock;
        this.deleteWindow = deleteWindow;
        this.bannedWords = bannedWords.stream().map(w -> w.strip().toLowerCase(Locale.ROOT))
                .filter(w -> !w.isEmpty()).collect(java.util.stream.Collectors.toUnmodifiableSet());
    }

    // ---------- Create ----------

    /**
     * Лаб 8: автор відгуку — користувач. Якщо користувача з таким іменем ще немає, він створюється
     * з роллю USER. Пошук/створення користувача і збереження відгуку — одна транзакція.
     */
    @Transactional
    public Comment add(long bookId, String author, String text) {
        ValidationException.requirePositiveId(bookId, "Book id");
        String a = validAuthor(author);
        String t = validText(text);
        requireBook(bookId);
        User user = users.findByUsername(a).orElseGet(() -> users.add(a, User.ROLE_USER));
        return comments.add(bookId, user.id(), t, now());
    }

    // ---------- Read ----------

    public Comment get(long commentId) {
        ValidationException.requirePositiveId(commentId, "Comment id");
        return comments.findById(commentId)
                .orElseThrow(() -> new NotFoundException("Comment " + commentId + " not found"));
    }

    /** Лаб 8: усі відгуки користувача разом із книгами (сторінка /users/{id}/comments). */
    public List<CommentWithBook> getCommentsByUser(long userId) {
        ValidationException.requirePositiveId(userId, "User id");
        if (users.findById(userId).isEmpty()) {
            throw new NotFoundException("User " + userId + " not found");
        }
        return comments.findByUserId(userId);
    }

    /** Відгуки книги, новіші зверху. */
    public List<Comment> listForBook(long bookId) {
        ValidationException.requirePositiveId(bookId, "Book id");
        requireBook(bookId);
        return comments.findByBookId(bookId);
    }

    // ---------- Update ----------

    /**
     * Змінює текст відгуку; дозволено лише протягом того самого вікна, що й видалення.
     * Лаб 9: редагувати можна лише власний відгук (адміністратор чужі тексти не переписує).
     */
    @Transactional
    public Comment editText(long commentId, String text, Actor actor) {
        String t = validText(text);
        Comment comment = get(commentId);
        if (!isOwner(comment, actor)) {
            throw new ForbiddenException("Only the author can edit comment " + commentId);
        }
        requireWindow(comment, "змінений");
        comments.updateText(commentId, t);
        return new Comment(comment.id(), comment.bookId(), comment.userId(), comment.author(), t, comment.createdAt());
    }

    // ---------- Delete ----------

    /**
     * Лаб 10: видалення відгуку з повною валідацією. Порядок перевірок:
     * <ol>
     *   <li>параметри запиту (без звернення до сховища): ідентифікатори &gt; 0, createdAt заданий
     *       і не в майбутньому → {@link InvalidCommentDeleteException};</li>
     *   <li>бізнес-правило: відгук старший за вікно видалення → {@link CommentTooOldException}
     *       (адміністратор — без обмеження, лаб 9);</li>
     *   <li>дані сховища: книга існує ({@link BookNotFoundException}), відгук належить книзі,
     *       createdAt збігається зі збереженим (клієнт не може «омолодити» відгук), права автора (403);</li>
     *   <li>лише після цього — порт репозиторію {@code delete(bookId, commentId)}.</li>
     * </ol>
     */
    @Transactional
    public void delete(long bookId, long commentId, Instant createdAt, Actor actor) {
        if (bookId <= 0 || commentId <= 0) {
            throw new InvalidCommentDeleteException(
                    "Ідентифікатори книги та коментаря мають бути додатними (bookId=" + bookId + ", commentId=" + commentId + ")");
        }
        if (createdAt == null) {
            throw new InvalidCommentDeleteException("Не вказано час створення коментаря (createdAt)");
        }
        if (createdAt.isAfter(now().plusSeconds(60))) {
            throw new InvalidCommentDeleteException("Час створення коментаря (createdAt) не може бути в майбутньому");
        }
        if (actor == null) {
            throw new ForbiddenException("Anonymous users cannot delete comments");
        }
        if (!actor.admin() && !now().isBefore(createdAt.plus(deleteWindow))) {
            throw new CommentTooOldException(tooOldMessage("видалений"));
        }
        if (books.findById(bookId).isEmpty()) {
            throw new BookNotFoundException(bookId);
        }
        Comment comment = comments.findById(commentId)
                .filter(c -> c.bookId() == bookId)
                .orElseThrow(() -> new NotFoundException("Comment " + commentId + " not found for book " + bookId));
        if (!comment.createdAt().equals(createdAt)) {
            throw new InvalidCommentDeleteException("Час створення коментаря (createdAt) не збігається зі збереженим");
        }
        if (!actor.admin() && !isOwner(comment, actor)) {
            throw new ForbiddenException("Only the author or an administrator can delete comment " + commentId);
        }
        comments.delete(bookId, commentId);
    }

    /**
     * Видаляє відгук і повертає його (для журналу).
     * Лаб 9: автор — протягом вікна видалення, ADMIN — будь-коли, інші — ForbiddenException (403).
     * Лаб 10: правила перевіряє {@link #delete(long, long, Instant, Actor)}; час створення береться зі сховища.
     */
    @Transactional
    public Comment delete(long commentId, Actor actor) {
        Comment comment = get(commentId);
        delete(comment.bookId(), commentId, comment.createdAt(), actor);
        return comment;
    }

    /** Видалення через вкладений маршрут /books/{bookId}/comments/{commentId}: відгук має належати книзі. */
    @Transactional
    public Comment delete(long bookId, long commentId, Actor actor) {
        ValidationException.requirePositiveId(bookId, "Book id");
        requireBook(bookId);
        Comment comment = get(commentId);
        if (comment.bookId() != bookId) {
            throw new NotFoundException("Comment " + commentId + " not found for book " + bookId);
        }
        delete(bookId, commentId, comment.createdAt(), actor);
        return comment;
    }

    /** Лаб 9: чи показувати користувачу кнопку «Видалити» (ті самі правила, що й у delete). */
    public boolean canDelete(Comment comment, Actor actor) {
        return actor != null && (actor.admin() || (isOwner(comment, actor) && canDelete(comment)));
    }

    private static boolean isOwner(Comment comment, Actor actor) {
        return actor != null && comment.author().equals(actor.username());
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
            throw new CommentTooOldException(tooOldMessage(action));
        }
    }

    /** «Коментар створено більше ніж 24 години тому і не може бути видалений». */
    private String tooOldMessage(String action) {
        return "Коментар створено більше ніж " + describeUa(deleteWindow) + " тому і не може бути " + action;
    }

    private static String validAuthor(String author) {
        String a = author == null ? "" : author.strip();
        if (a.isEmpty()) throw new ValidationException("Field 'author' is required");
        if (a.length() > AUTHOR_MAX) throw new ValidationException("Field 'author' must be at most " + AUTHOR_MAX + " characters");
        return a;
    }

    /** Валідація тексту (add, editText). Лаб 10: + заборонені слова → InappropriateCommentException. */
    private String validText(String text) {
        String t = text == null ? "" : text.strip();
        if (t.isEmpty()) throw new ValidationException("Field 'text' is required");
        if (t.length() > TEXT_MAX) throw new ValidationException("Field 'text' must be at most " + TEXT_MAX + " characters");
        List<String> found = findBannedWords(t);
        if (!found.isEmpty()) throw new InappropriateCommentException(found);
        return t;
    }

    /** Лаб 10: заборонені слова в тексті (цілими словами, без урахування регістру), у порядку появи. */
    public List<String> findBannedWords(String text) {
        if (bannedWords.isEmpty() || text == null) return List.of();
        return java.util.Arrays.stream(text.toLowerCase(Locale.ROOT).split("[^\\p{L}\\p{N}]+"))
                .filter(bannedWords::contains).distinct().toList();
    }

    /** 24h → "24 години", 1h → "1 годину", 30m → "30 хвилин". */
    static String describeUa(Duration d) {
        boolean hours = d.toMinutes() % 60 == 0;
        long n = hours ? d.toHours() : d.toMinutes();
        String[] forms = hours ? new String[]{"годину", "години", "годин"} : new String[]{"хвилину", "хвилини", "хвилин"};
        long n10 = n % 10, n100 = n % 100;
        String form = n10 == 1 && n100 != 11 ? forms[0] : (n10 >= 2 && n10 <= 4 && (n100 < 12 || n100 > 14)) ? forms[1] : forms[2];
        return n + " " + form;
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
