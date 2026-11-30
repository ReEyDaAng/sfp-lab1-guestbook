package ua.sumdu.bookcatalog.core.service;

import ua.sumdu.bookcatalog.core.error.NotFoundException;
import ua.sumdu.bookcatalog.core.error.ValidationException;
import ua.sumdu.bookcatalog.core.model.Book;
import ua.sumdu.bookcatalog.core.model.BookDetails;
import ua.sumdu.bookcatalog.core.page.Page;
import ua.sumdu.bookcatalog.core.page.PageRequest;
import ua.sumdu.bookcatalog.core.port.CatalogRepositoryPort;
import ua.sumdu.bookcatalog.core.port.CommentRepositoryPort;

import jakarta.annotation.security.RolesAllowed;
import jakarta.transaction.Transactional;

import java.time.Year;

/** Сценарії роботи з каталогом: пошук зі сторінками та сторінка книги. */
public class CatalogService {

    public static final int QUERY_MAX = 100;
    public static final int TITLE_MAX = 200;
    public static final int AUTHOR_MAX = 200;
    public static final int YEAR_MIN = 1;
    /** Лаб 9: роль, якій дозволено змінювати каталог (без префікса ROLE_). */
    public static final String ADMIN = "ADMIN";

    private final CatalogRepositoryPort books;
    private final CommentRepositoryPort comments;

    public CatalogService(CatalogRepositoryPort books, CommentRepositoryPort comments) {
        this.books = books;
        this.comments = comments;
    }

    public Page<Book> search(String query, PageRequest request) {
        String q = query == null ? null : query.strip();
        if (q != null && q.length() > QUERY_MAX) {
            throw new ValidationException("Parameter 'q' must be at most " + QUERY_MAX + " characters");
        }
        return books.search(q == null || q.isEmpty() ? null : q, request);
    }

    /**
     * Лаб 6: додавання книги. Правила домену: назва й автор обов'язкові (не довші за 200 символів),
     * рік видання — від 1 до поточного.
     */
    @Transactional
    @RolesAllowed(ADMIN)   // лаб 9: метод-рівнева безпека (JSR-250) — другий рубіж після правил URL
    public Book addBook(String title, String author, int year) {
        String t = validTitle(title);
        String a = validAuthor(author);
        validYear(year);
        return books.add(t, a, year);
    }

    /** Лаб 9: редагування книги (лише ADMIN). */
    @Transactional
    @RolesAllowed(ADMIN)
    public Book updateBook(long id, String title, String author, int year) {
        ValidationException.requirePositiveId(id, "Book id");
        String t = validTitle(title);
        String a = validAuthor(author);
        validYear(year);
        if (!books.update(id, t, a, year)) {
            throw new NotFoundException("Book " + id + " not found");
        }
        return new Book(id, t, a, year);
    }

    private static String validTitle(String title) {
        String t = title == null ? "" : title.strip();
        if (t.isEmpty()) throw new ValidationException("Field 'title' is required");
        if (t.length() > TITLE_MAX) throw new ValidationException("Field 'title' must be at most " + TITLE_MAX + " characters");
        return t;
    }

    private static String validAuthor(String author) {
        String a = author == null ? "" : author.strip();
        if (a.isEmpty()) throw new ValidationException("Field 'author' is required");
        if (a.length() > AUTHOR_MAX) throw new ValidationException("Field 'author' must be at most " + AUTHOR_MAX + " characters");
        return a;
    }

    private static void validYear(int year) {
        int maxYear = Year.now().getValue();
        if (year < YEAR_MIN || year > maxYear) {
            throw new ValidationException("Field 'year' must be between " + YEAR_MIN + " and " + maxYear);
        }
    }

    /** Лаб 8: видалення книги; відгуки видаляються каскадно (CascadeType.ALL у persistence). */
    @Transactional
    @RolesAllowed(ADMIN)
    public void deleteBook(long id) {
        ValidationException.requirePositiveId(id, "Book id");
        if (!books.delete(id)) {
            throw new NotFoundException("Book " + id + " not found");
        }
    }

    public BookDetails getBook(long id) {
        ValidationException.requirePositiveId(id, "Book id");
        Book book = books.findById(id)
                .orElseThrow(() -> new NotFoundException("Book " + id + " not found"));
        return new BookDetails(book, comments.findByBookId(id));
    }
}
