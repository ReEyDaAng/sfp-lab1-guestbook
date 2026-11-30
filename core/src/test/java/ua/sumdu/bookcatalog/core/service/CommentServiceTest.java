package ua.sumdu.bookcatalog.core.service;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import ua.sumdu.bookcatalog.core.error.BookNotFoundException;
import ua.sumdu.bookcatalog.core.error.CommentTooOldException;
import ua.sumdu.bookcatalog.core.error.ForbiddenException;
import ua.sumdu.bookcatalog.core.error.InappropriateCommentException;
import ua.sumdu.bookcatalog.core.error.InvalidCommentDeleteException;
import ua.sumdu.bookcatalog.core.model.Actor;
import ua.sumdu.bookcatalog.core.model.Book;
import ua.sumdu.bookcatalog.core.model.Comment;
import ua.sumdu.bookcatalog.core.model.User;
import ua.sumdu.bookcatalog.core.port.CatalogRepositoryPort;
import ua.sumdu.bookcatalog.core.port.CommentRepositoryPort;
import ua.sumdu.bookcatalog.core.port.UserRepositoryPort;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Optional;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

/**
 * Лаб 10: юніт-тести CommentService з Mockito — порти репозиторіїв замінено моками,
 * тож перевіряється лише логіка сервісу: які винятки він кидає і чи викликає репозиторій.
 */
class CommentServiceTest {

    private static final Instant NOW = Instant.parse("2026-11-30T12:00:00Z");
    private static final Actor OLENA = Actor.user("Олена");
    private static final Actor ADMIN = Actor.admin("admin");
    private static final long BOOK = 1L, COMMENT = 2L;

    private CommentRepositoryPort repo;
    private CatalogRepositoryPort books;
    private UserRepositoryPort users;
    private CommentService service;

    @BeforeEach
    void setUp() {
        repo = mock(CommentRepositoryPort.class);
        books = mock(CatalogRepositoryPort.class);
        users = mock(UserRepositoryPort.class);
        service = new CommentService(books, repo, users, Clock.fixed(NOW, ZoneOffset.UTC),
                Duration.ofHours(24), Set.of("казино", "спам"));
    }

    /** Відгук Олени до книги 1, створений {@code age} тому. */
    private Instant stored(Duration age) {
        Instant createdAt = NOW.minus(age);
        when(books.findById(BOOK)).thenReturn(Optional.of(new Book(BOOK, "Кобзар", "Тарас Шевченко", 1840)));
        when(repo.findById(COMMENT)).thenReturn(Optional.of(new Comment(COMMENT, BOOK, 7, "Олена", "text", createdAt)));
        return createdAt;
    }

    // ---------- невалідні дані: виняток, репозиторій не викликається ----------

    @ParameterizedTest(name = "bookId={0}, commentId={1}")
    @CsvSource({"0, 2", "-1, 2", "1, 0", "1, -5"})
    void invalidIdsAreRejectedWithoutTouchingRepository(long bookId, long commentId) {
        var e = assertThrows(InvalidCommentDeleteException.class,
                () -> service.delete(bookId, commentId, NOW.minusSeconds(60), OLENA));
        assertEquals("Ідентифікатори книги та коментаря мають бути додатними (bookId=" + bookId
                + ", commentId=" + commentId + ")", e.getMessage());
        verifyNoInteractions(repo, books);
    }

    @Test
    void missingCreatedAtIsRejected() {
        var e = assertThrows(InvalidCommentDeleteException.class, () -> service.delete(BOOK, COMMENT, null, OLENA));
        assertEquals("Не вказано час створення коментаря (createdAt)", e.getMessage());
        verifyNoInteractions(repo, books);
    }

    @Test
    void createdAtInFutureIsRejected() {
        assertThrows(InvalidCommentDeleteException.class,
                () -> service.delete(BOOK, COMMENT, NOW.plus(Duration.ofHours(1)), OLENA));
        verifyNoInteractions(repo);
    }

    @Test
    void commentOlderThan24HoursIsTooOld() {
        Instant createdAt = NOW.minus(Duration.ofHours(25));
        var e = assertThrows(CommentTooOldException.class, () -> service.delete(BOOK, COMMENT, createdAt, OLENA));
        assertEquals("Коментар створено більше ніж 24 години тому і не може бути видалений", e.getMessage());
        verifyNoInteractions(repo);
    }

    @Test
    void exactly24HoursIsAlreadyTooOld() {
        assertThrows(CommentTooOldException.class,
                () -> service.delete(BOOK, COMMENT, NOW.minus(Duration.ofHours(24)), OLENA));
        verifyNoInteractions(repo);
    }

    // ---------- дані сховища ----------

    @Test
    void unknownBookIsNotFound() {
        when(books.findById(99L)).thenReturn(Optional.empty());
        var e = assertThrows(BookNotFoundException.class, () -> service.delete(99L, COMMENT, NOW.minusSeconds(60), OLENA));
        assertEquals("Книгу з id=99 не знайдено", e.getMessage());
        verifyNoInteractions(repo);
    }

    @Test
    void forgedCreatedAtIsRejected() {
        stored(Duration.ofHours(30));   // насправді відгук старий
        var e = assertThrows(InvalidCommentDeleteException.class,
                () -> service.delete(BOOK, COMMENT, NOW.minusSeconds(60), OLENA));   // клієнт надіслав «свіжий» час
        assertEquals("Час створення коментаря (createdAt) не збігається зі збереженим", e.getMessage());
        verify(repo, never()).delete(anyLong(), anyLong());
    }

    @Test
    void foreignCommentIsForbidden() {
        Instant createdAt = stored(Duration.ofHours(1));
        assertThrows(ForbiddenException.class, () -> service.delete(BOOK, COMMENT, createdAt, Actor.user("Андрій")));
        verify(repo, never()).delete(anyLong(), anyLong());
    }

    // ---------- успішні сценарії ----------

    @Test
    void validRequestDeletesThroughPort() {
        Instant createdAt = stored(Duration.ofHours(23));
        service.delete(BOOK, COMMENT, createdAt, OLENA);
        verify(repo).delete(BOOK, COMMENT);
    }

    @Test
    void adminDeletesOldCommentToo() {
        Instant createdAt = stored(Duration.ofDays(3));
        service.delete(BOOK, COMMENT, createdAt, ADMIN);
        verify(repo).delete(BOOK, COMMENT);
    }

    // ---------- +20 %: заборонені слова ----------

    @Test
    void bannedWordsAreRejectedBeforeSaving() {
        var e = assertThrows(InappropriateCommentException.class,
                () -> service.add(BOOK, "Олена", "Найкраще КАЗИНО онлайн, спам і ще раз Спам"));
        assertEquals(List.of("казино", "спам"), e.words());
        assertEquals("Коментар містить заборонені слова: казино, спам", e.getMessage());
        verifyNoInteractions(repo, users);
    }

    @Test
    void bannedWordMustBeAWholeWord() {
        when(books.findById(BOOK)).thenReturn(Optional.of(new Book(BOOK, "Кобзар", "Тарас Шевченко", 1840)));
        when(users.findByUsername("Олена")).thenReturn(Optional.of(new User(7, "Олена", User.ROLE_USER)));
        when(repo.add(anyLong(), anyLong(), any(), any())).thenReturn(new Comment(5, BOOK, 7, "Олена", "Спамер", NOW));
        service.add(BOOK, "Олена", "Спамер — не те саме слово");   // «Спамер» ≠ «спам»
        verify(repo).add(BOOK, 7, "Спамер — не те саме слово", NOW);
    }

    @Test
    void ukrainianPluralsInWindowDescription() {
        assertEquals("24 години", CommentService.describeUa(Duration.ofHours(24)));
        assertEquals("1 годину", CommentService.describeUa(Duration.ofHours(1)));
        assertEquals("12 годин", CommentService.describeUa(Duration.ofHours(12)));
        assertEquals("30 хвилин", CommentService.describeUa(Duration.ofMinutes(30)));
    }
}
