package ua.sumdu.bookcatalog.persistence;

import org.h2.jdbcx.JdbcConnectionPool;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import ua.sumdu.bookcatalog.core.model.Book;
import ua.sumdu.bookcatalog.core.model.Comment;
import ua.sumdu.bookcatalog.core.page.Page;
import ua.sumdu.bookcatalog.core.page.PageRequest;
import ua.sumdu.bookcatalog.core.port.CatalogRepositoryPort;
import ua.sumdu.bookcatalog.core.port.CommentRepositoryPort;

import javax.sql.DataSource;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Інтеграційні тести адаптерів на окремій in-memory базі H2.
 * Біни Spring — звичайні об'єкти: без контейнера їх можна створити вручну, передавши залежності в конструктор.
 */
class JdbcRepositoriesTest {

    private CatalogRepositoryPort catalog;
    private CommentRepositoryPort comments;

    @BeforeEach
    void setUp() {
        DataSource ds = JdbcConnectionPool.create("jdbc:h2:mem:" + UUID.randomUUID() + ";DB_CLOSE_DELAY=-1", "sa", "");
        new SchemaInitializer(ds, true).initialize();
        catalog = new JdbcCatalogRepository(ds);
        comments = new JdbcCommentRepository(ds);
    }

    @Test
    void paginationReturnsRequestedSliceAndTotals() {
        Page<Book> p = catalog.search(null, PageRequest.of(2, 5, "title"));
        assertEquals(18, p.totalItems());
        assertEquals(4, p.totalPages());
        assertEquals(5, p.items().size());
        Page<Book> last = catalog.search(null, PageRequest.of(4, 5, "title"));
        assertEquals(3, last.items().size());
    }

    @Test
    void searchIsCaseInsensitiveByTitleAndAuthor() {
        assertEquals(2, catalog.search("БАГРЯНИЙ", PageRequest.of(1, 10, null)).totalItems());
        assertEquals(2, catalog.search("clean", PageRequest.of(1, 10, null)).totalItems());
        assertEquals(0, catalog.search("%", PageRequest.of(1, 10, null)).totalItems(), "LIKE wildcards are escaped");
    }

    @Test
    void sortByYearDescending() {
        List<Book> items = catalog.search(null, PageRequest.of(1, 50, "year,desc")).items();
        for (int i = 1; i < items.size(); i++) {
            assertTrue(items.get(i - 1).year() >= items.get(i).year());
        }
    }

    @Test
    void addBookAssignsIdAndIsSearchable() {
        Book b = catalog.add("Енеїда", "Іван Котляревський", 1798);
        assertTrue(b.id() > 18);
        assertEquals(b, catalog.findById(b.id()).orElseThrow());
        assertEquals(19, catalog.search(null, PageRequest.of(1, 50, null)).totalItems());
        assertEquals(1, catalog.search("котляревський", PageRequest.of(1, 10, null)).totalItems());
    }

    @Test
    void commentRoundTrip() {
        Instant at = Instant.parse("2026-11-29T12:00:00Z");
        Comment saved = comments.add(2, "Олена", "Чудова п'єса", at);
        assertEquals(saved, comments.findById(saved.id()).orElseThrow());
        assertEquals(saved, comments.findByBookId(2).get(0));
        assertTrue(comments.updateText(saved.id(), "Оновлений текст"));
        assertEquals("Оновлений текст", comments.findById(saved.id()).orElseThrow().text());
        assertFalse(comments.updateText(99_999, "x"));
        assertTrue(comments.delete(saved.id()));
        assertFalse(comments.delete(saved.id()));
        assertTrue(comments.findById(saved.id()).isEmpty());
    }
}
