package ua.sumdu.bookcatalog.core.service;

import ua.sumdu.bookcatalog.core.error.NotFoundException;
import ua.sumdu.bookcatalog.core.error.ValidationException;
import ua.sumdu.bookcatalog.core.model.Book;
import ua.sumdu.bookcatalog.core.model.BookDetails;
import ua.sumdu.bookcatalog.core.page.Page;
import ua.sumdu.bookcatalog.core.page.PageRequest;
import ua.sumdu.bookcatalog.core.port.CatalogRepositoryPort;
import ua.sumdu.bookcatalog.core.port.CommentRepositoryPort;

import jakarta.transaction.Transactional;

import java.time.Year;

/** Сценарії роботи з каталогом: пошук зі сторінками та сторінка книги. */
public class CatalogService {

    public static final int QUERY_MAX = 100;
    public static final int TITLE_MAX = 200;
    public static final int AUTHOR_MAX = 200;
    public static final int YEAR_MIN = 1;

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
    public Book addBook(String title, String author, int year) {
        String t = title == null ? "" : title.strip();
        String a = author == null ? "" : author.strip();
        if (t.isEmpty()) throw new ValidationException("Field 'title' is required");
        if (t.length() > TITLE_MAX) throw new ValidationException("Field 'title' must be at most " + TITLE_MAX + " characters");
        if (a.isEmpty()) throw new ValidationException("Field 'author' is required");
        if (a.length() > AUTHOR_MAX) throw new ValidationException("Field 'author' must be at most " + AUTHOR_MAX + " characters");
        int maxYear = Year.now().getValue();
        if (year < YEAR_MIN || year > maxYear) {
            throw new ValidationException("Field 'year' must be between " + YEAR_MIN + " and " + maxYear);
        }
        return books.add(t, a, year);
    }

    /** Лаб 8: видалення книги; відгуки видаляються каскадно (CascadeType.ALL у persistence). */
    @Transactional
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
