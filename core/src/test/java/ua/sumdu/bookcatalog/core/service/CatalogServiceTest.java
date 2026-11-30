package ua.sumdu.bookcatalog.core.service;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import ua.sumdu.bookcatalog.core.error.NotFoundException;
import ua.sumdu.bookcatalog.core.error.ValidationException;
import ua.sumdu.bookcatalog.core.model.Book;

import java.time.Year;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class CatalogServiceTest {

    private InMemoryRepositories repos;
    private CatalogService service;

    @BeforeEach
    void setUp() {
        repos = new InMemoryRepositories();
        service = new CatalogService(repos.catalog, repos.commentRepo);
    }

    @Test
    void addBookTrimsAndStores() {
        Book b = service.addBook("  Енеїда ", " Іван Котляревський ", 1798);
        assertEquals("Енеїда", b.title());
        assertEquals("Іван Котляревський", b.author());
        assertEquals(b, service.getBook(b.id()).book());
    }

    @Test
    void addBookValidatesFields() {
        assertThrows(ValidationException.class, () -> service.addBook(" ", "Автор", 2000));
        assertThrows(ValidationException.class, () -> service.addBook("Назва", null, 2000));
        assertThrows(ValidationException.class, () -> service.addBook("t".repeat(201), "Автор", 2000));
        assertThrows(ValidationException.class, () -> service.addBook("Назва", "Автор", 0));
        assertThrows(ValidationException.class, () -> service.addBook("Назва", "Автор", Year.now().getValue() + 1));
    }

    @Test
    void deleteBookRemovesItsComments() {
        Book b = service.addBook("Енеїда", "Іван Котляревський", 1798);
        long userId = repos.userRepo.add("Читач", "USER").id();
        repos.commentRepo.add(b.id(), userId, "Відгук", java.time.Instant.now());
        service.deleteBook(b.id());
        assertThrows(NotFoundException.class, () -> service.getBook(b.id()));
        assertEquals(0, repos.comments.size());
        assertThrows(NotFoundException.class, () -> service.deleteBook(b.id()));
        assertThrows(ValidationException.class, () -> service.deleteBook(0));
    }

    @Test
    void getBookValidatesId() {
        assertThrows(ValidationException.class, () -> service.getBook(0));
        assertThrows(NotFoundException.class, () -> service.getBook(42));
    }

    @Test
    void updateBookValidatesAndStores() {
        Book b = service.addBook("Енеїда", "Котляревський", 1798);
        Book u = service.updateBook(b.id(), " Енеїда ", " Іван Котляревський ", 1798);
        assertEquals("Іван Котляревський", u.author());
        assertEquals(u, service.getBook(b.id()).book());
        assertThrows(NotFoundException.class, () -> service.updateBook(999, "Назва", "Автор", 2000));
        assertThrows(ValidationException.class, () -> service.updateBook(b.id(), "", "Автор", 2000));
        assertThrows(ValidationException.class, () -> service.updateBook(0, "Назва", "Автор", 2000));
    }
}
