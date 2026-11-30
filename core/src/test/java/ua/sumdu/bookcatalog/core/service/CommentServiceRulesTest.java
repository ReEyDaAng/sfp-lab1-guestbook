package ua.sumdu.bookcatalog.core.service;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import ua.sumdu.bookcatalog.core.error.BusinessRuleViolationException;
import ua.sumdu.bookcatalog.core.error.ForbiddenException;
import ua.sumdu.bookcatalog.core.error.NotFoundException;
import ua.sumdu.bookcatalog.core.error.ValidationException;
import ua.sumdu.bookcatalog.core.model.Actor;
import ua.sumdu.bookcatalog.core.model.Book;
import ua.sumdu.bookcatalog.core.model.Comment;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneId;
import java.time.ZoneOffset;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Правила CommentService на фейкових репозиторіях у пам'яті (лаб 4–9). Mockito-тести — у CommentServiceTest (лаб 10). */
class CommentServiceRulesTest {

    private static final Instant T0 = Instant.parse("2026-11-01T10:00:00Z");
    private static final Actor OLENA = Actor.user("Олена");
    private static final Actor ANDRIY = Actor.user("Андрій");
    private static final Actor ADMIN = Actor.admin("admin");

    /** Годинник, який тест може «перемотувати». */
    private static final class MutableClock extends Clock {
        Instant now = T0;
        @Override public ZoneId getZone() { return ZoneOffset.UTC; }
        @Override public Clock withZone(ZoneId zone) { return this; }
        @Override public Instant instant() { return now; }
    }

    private InMemoryRepositories repos;
    private MutableClock clock;
    private CommentService service;

    @BeforeEach
    void setUp() {
        repos = new InMemoryRepositories();
        repos.books.put(1L, new Book(1, "Кобзар", "Тарас Шевченко", 1840));
        repos.books.put(2L, new Book(2, "Лісова пісня", "Леся Українка", 1911));
        clock = new MutableClock();
        service = new CommentService(repos.catalog, repos.commentRepo, repos.userRepo, clock);
    }

    @Test
    void addStoresTrimmedCommentWithCurrentTime() {
        Comment c = service.add(1, "  Олена ", " Чудова книга ");
        assertEquals("Олена", c.author());
        assertEquals("Чудова книга", c.text());
        assertEquals(T0, c.createdAt());
    }

    @Test
    void addRejectsBlankAuthorAndText() {
        assertThrows(ValidationException.class, () -> service.add(1, "   ", "text"));
        assertThrows(ValidationException.class, () -> service.add(1, "Олена", null));
    }

    @Test
    void addRejectsTooLongFields() {
        assertThrows(ValidationException.class, () -> service.add(1, "a".repeat(65), "text"));
        assertThrows(ValidationException.class, () -> service.add(1, "Олена", "t".repeat(1001)));
        service.add(1, "a".repeat(64), "t".repeat(1000)); // межові значення допустимі
    }

    @Test
    void addToUnknownBookIsNotFound() {
        assertThrows(NotFoundException.class, () -> service.add(99, "Олена", "text"));
    }

    @Test
    void deleteIsAllowedWithin24Hours() {
        Comment c = service.add(1, "Олена", "text");
        clock.now = T0.plus(Duration.ofHours(24)).minusSeconds(1);
        assertTrue(service.canDelete(c));
        service.delete(1, c.id(), OLENA);
        assertTrue(repos.comments.isEmpty());
    }

    @Test
    void deleteAfter24HoursIsConflict() {
        Comment c = service.add(1, "Олена", "text");
        clock.now = T0.plus(Duration.ofHours(24));
        assertFalse(service.canDelete(c));
        assertThrows(BusinessRuleViolationException.class, () -> service.delete(1, c.id(), OLENA));
        assertEquals(1, repos.comments.size(), "comment must stay in storage");
    }

    @Test
    void authorBecomesUserAndUserCommentsAreListed() {
        Comment a = service.add(1, "Олена", "Перший");
        Comment b = service.add(2, "Олена", "Другий");
        service.add(2, "Андрій", "Інший автор");
        assertEquals(a.userId(), b.userId(), "same username → same user");
        assertEquals(2, repos.users.size());
        var mine = service.getCommentsByUser(a.userId());
        assertEquals(2, mine.size());
        assertEquals(java.util.Set.of("Кобзар", "Лісова пісня"),
                java.util.Set.of(mine.get(0).book().title(), mine.get(1).book().title()), "comment carries its book");
        assertThrows(NotFoundException.class, () -> service.getCommentsByUser(99));
        assertThrows(ValidationException.class, () -> service.getCommentsByUser(0));
    }

    @Test
    void idsMustBePositive() {
        assertThrows(ValidationException.class, () -> service.add(0, "Олена", "text"));
        assertThrows(ValidationException.class, () -> service.get(-1));
        assertThrows(ValidationException.class, () -> service.delete(-5, OLENA));
    }

    @Test
    void crudByCommentId() {
        Comment c = service.add(2, "Олена", "Перша версія");
        assertEquals(c, service.get(c.id()));
        assertEquals(1, service.listForBook(2).size());
        Comment edited = service.editText(c.id(), "  Друга версія ", OLENA);
        assertEquals("Друга версія", edited.text());
        assertEquals("Друга версія", service.get(c.id()).text());
        assertEquals(c.createdAt(), edited.createdAt(), "edit keeps creation time");
        service.delete(c.id(), OLENA);
        assertThrows(NotFoundException.class, () -> service.get(c.id()));
    }

    @Test
    void editAfterWindowIsConflict() {
        Comment c = service.add(1, "Олена", "text");
        clock.now = T0.plus(Duration.ofHours(25));
        var e = assertThrows(BusinessRuleViolationException.class, () -> service.editText(c.id(), "new", OLENA));
        assertEquals("Коментар створено більше ніж 24 години тому і не може бути змінений", e.getMessage());
        assertThrows(ValidationException.class, () -> service.editText(c.id(), "   ", OLENA), "text validated before rule");
    }

    @Test
    void deleteWindowIsConfigurable() {
        var shortWindow = new CommentService(repos.catalog, repos.commentRepo, repos.userRepo, clock, Duration.ofMinutes(30));
        Comment c = shortWindow.add(1, "Олена", "text");
        clock.now = T0.plus(Duration.ofMinutes(30));
        var e = assertThrows(BusinessRuleViolationException.class, () -> shortWindow.delete(1, c.id(), OLENA));
        assertTrue(e.getMessage().contains("більше ніж 30 хвилин тому"), e.getMessage());
        assertThrows(IllegalArgumentException.class,
                () -> new CommentService(repos.catalog, repos.commentRepo, repos.userRepo, clock, Duration.ZERO));
    }

    @Test
    void deleteOfCommentFromAnotherBookIsNotFound() {
        Comment c = service.add(1, "Олена", "text");
        assertThrows(NotFoundException.class, () -> service.delete(2, c.id(), OLENA));
        assertThrows(NotFoundException.class, () -> service.delete(1, 12345, OLENA));
    }

    // ---------- Лаб 9: права на відгук ----------

    @Test
    void onlyAuthorOrAdminMayDelete() {
        Comment c = service.add(1, "Олена", "text");
        assertThrows(ForbiddenException.class, () -> service.delete(1, c.id(), ANDRIY));
        assertThrows(ForbiddenException.class, () -> service.editText(c.id(), "чуже", ANDRIY));
        assertThrows(ForbiddenException.class, () -> service.editText(c.id(), "чуже", ADMIN), "admin does not rewrite texts");
        assertFalse(service.canDelete(c, ANDRIY));
        assertTrue(service.canDelete(c, OLENA));
        assertTrue(service.canDelete(c, ADMIN));
        assertFalse(service.canDelete(c, null));
    }

    @Test
    void adminDeletesAnyCommentEvenAfterWindow() {
        Comment c = service.add(1, "Олена", "text");
        clock.now = T0.plus(Duration.ofDays(3));
        assertFalse(service.canDelete(c, OLENA), "author's window is over");
        assertTrue(service.canDelete(c, ADMIN));
        service.delete(1, c.id(), ADMIN);
        assertTrue(repos.comments.isEmpty());
    }
}
