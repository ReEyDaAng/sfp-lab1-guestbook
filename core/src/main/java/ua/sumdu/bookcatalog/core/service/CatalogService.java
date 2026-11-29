package ua.sumdu.bookcatalog.core.service;

import ua.sumdu.bookcatalog.core.error.NotFoundException;
import ua.sumdu.bookcatalog.core.error.ValidationException;
import ua.sumdu.bookcatalog.core.model.Book;
import ua.sumdu.bookcatalog.core.model.BookDetails;
import ua.sumdu.bookcatalog.core.page.Page;
import ua.sumdu.bookcatalog.core.page.PageRequest;
import ua.sumdu.bookcatalog.core.port.CatalogRepositoryPort;
import ua.sumdu.bookcatalog.core.port.CommentRepositoryPort;

/** Сценарії роботи з каталогом: пошук зі сторінками та сторінка книги. */
public class CatalogService {

    public static final int QUERY_MAX = 100;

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

    public BookDetails getBook(long id) {
        ValidationException.requirePositiveId(id, "Book id");
        Book book = books.findById(id)
                .orElseThrow(() -> new NotFoundException("Book " + id + " not found"));
        return new BookDetails(book, comments.findByBookId(id));
    }
}
