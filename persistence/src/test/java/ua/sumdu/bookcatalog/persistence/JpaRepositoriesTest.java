package ua.sumdu.bookcatalog.persistence;

import jakarta.persistence.EntityManager;
import org.hibernate.Hibernate;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.context.annotation.Import;
import org.springframework.jdbc.core.JdbcTemplate;
import ua.sumdu.bookcatalog.core.model.Book;
import ua.sumdu.bookcatalog.core.model.Comment;
import ua.sumdu.bookcatalog.core.model.CommentWithBook;
import ua.sumdu.bookcatalog.core.model.User;
import ua.sumdu.bookcatalog.core.page.Page;
import ua.sumdu.bookcatalog.core.page.PageRequest;
import ua.sumdu.bookcatalog.persistence.entity.CommentEntity;
import ua.sumdu.bookcatalog.persistence.repository.CommentRepository;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Лаб 8: інтеграційні тести адаптерів на вбудованій H2. Схему й демо-дані створює Flyway
 * (V1__init.sql + V2__seed_data.sql), Hibernate валідує її (ddl-auto=validate).
 * Кожен тест виконується в транзакції, яка відкочується після завершення.
 */
@DataJpaTest
@Import({JpaCatalogRepository.class, JpaCommentRepository.class, JpaUserRepository.class})
class JpaRepositoriesTest {

    @Autowired JpaCatalogRepository catalog;
    @Autowired JpaCommentRepository comments;
    @Autowired JpaUserRepository users;
    @Autowired CommentRepository commentRepository;
    @Autowired EntityManager em;
    @Autowired JdbcTemplate jdbc;   // лише в тесті — щоб перевірити стан таблиць незалежно від Hibernate

    @Test
    void flywayAppliedBothMigrations() {
        List<String> versions = jdbc.queryForList(
                "SELECT \"version\" FROM \"flyway_schema_history\" WHERE \"success\" AND \"version\" IS NOT NULL ORDER BY \"installed_rank\"", String.class);
        assertEquals(List.of("1", "2"), versions);
        assertEquals(18, catalog.search(null, PageRequest.of(1, 50, null)).totalItems());
    }

    @Test
    void searchPagesSortsAndFilters() {
        Page<Book> page = catalog.search(null, PageRequest.of(2, 5, "year,desc"));
        assertEquals(18, page.totalItems());
        assertEquals(4, page.totalPages());
        assertEquals(5, page.items().size());
        assertEquals(2002, page.items().get(0).year());   // стор. 1: 2018 … 2003; стор. 2: 2002, 1999 …

        Page<Book> fowler = catalog.search("fowler", PageRequest.of(1, 10, "title"));
        assertEquals(List.of("Patterns of Enterprise Application Architecture", "Refactoring"),
                fowler.items().stream().map(Book::title).toList());

        assertEquals(2, catalog.search("БАГРЯН", PageRequest.of(1, 10, null)).totalItems());
        // % і _ шукаються буквально, а не як шаблони LIKE
        assertEquals(0, catalog.search("%", PageRequest.of(1, 10, null)).totalItems());
        assertEquals(0, catalog.search("_", PageRequest.of(1, 10, null)).totalItems());
    }

    @Test
    void commentRoundTripWithUser() {
        Book book = catalog.add("Енеїда", "Іван Котляревський", 1798);
        User user = users.add("Тестер", User.ROLE_USER);
        Instant now = Instant.now().truncatedTo(ChronoUnit.SECONDS);

        Comment c = comments.add(book.id(), user.id(), "Перша українська поема новою мовою", now);
        assertTrue(c.id() > 0);
        assertEquals("Тестер", c.author());
        assertEquals(user.id(), c.userId());

        assertTrue(comments.updateText(c.id(), "Оновлений текст"));
        em.flush();
        em.clear();
        assertEquals("Оновлений текст", comments.findById(c.id()).orElseThrow().text());
        assertEquals(now, comments.findById(c.id()).orElseThrow().createdAt());
        assertEquals(1, comments.findByBookId(book.id()).size());

        assertTrue(comments.delete(c.id()));
        assertFalse(comments.delete(c.id()));
        assertFalse(comments.updateText(c.id(), "x"));
    }

    @Test
    void commentsOfUserComeWithBooksNewestFirst() {
        long olena = users.findByUsername("Олена").orElseThrow().id();
        List<CommentWithBook> list = comments.findByUserId(olena);
        assertEquals(List.of("Effective Java", "Маруся Чурай", "Кобзар"),
                list.stream().map(cb -> cb.book().title()).toList());
        assertTrue(list.stream().allMatch(cb -> cb.comment().author().equals("Олена")));
    }

    @Test
    void deletingBookCascadesToComments() {
        long kobzar = catalog.search("Кобзар", PageRequest.of(1, 1, null)).items().get(0).id();
        assertEquals(2, comments.findByBookId(kobzar).size());

        assertTrue(catalog.delete(kobzar));
        em.flush();
        assertTrue(catalog.findById(kobzar).isEmpty());
        assertEquals(0, jdbc.queryForObject("SELECT COUNT(*) FROM comments WHERE book_id = ?", Integer.class, kobzar));
        assertFalse(catalog.delete(kobzar));
    }

    @Test
    void manyToOneIsLazy() {
        Long id = jdbc.queryForObject("SELECT MIN(id) FROM comments", Long.class);
        em.clear();
        CommentEntity c = commentRepository.findById(id).orElseThrow();
        assertFalse(Hibernate.isInitialized(c.getBook()), "book має бути LAZY-проксі");
        assertFalse(Hibernate.isInitialized(c.getBook().getComments()));
        assertEquals("Кобзар", c.getBook().getTitle());   // звернення до поля → SELECT книги
        assertTrue(Hibernate.isInitialized(c.getBook()));

        em.clear();
        CommentEntity fetched = commentRepository.findByUserId(c.getUser().getId()).get(0);
        assertTrue(Hibernate.isInitialized(fetched.getBook()), "JOIN FETCH завантажує книгу одразу");
    }
}
