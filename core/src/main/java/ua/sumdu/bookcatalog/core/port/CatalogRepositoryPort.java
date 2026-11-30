package ua.sumdu.bookcatalog.core.port;

import ua.sumdu.bookcatalog.core.model.Book;
import ua.sumdu.bookcatalog.core.page.Page;
import ua.sumdu.bookcatalog.core.page.PageRequest;

import java.util.Optional;

/** Вихідний порт: доступ до каталогу книг. Реалізується в модулі persistence. */
public interface CatalogRepositoryPort {

    /**
     * Пошук книг за підрядком у назві або авторі (без урахування регістру).
     * @param query рядок пошуку; null або порожній — без фільтра
     */
    Page<Book> search(String query, PageRequest request);

    Optional<Book> findById(long id);

    /** Лаб 6: зберігає нову книгу і повертає її з ідентифікатором, згенерованим сховищем. */
    Book add(String title, String author, int year);

    /** Лаб 8: видаляє книгу разом із її відгуками. @return true, якщо книга існувала */
    boolean delete(long id);

    /** Лаб 9: змінює дані книги. @return true, якщо книга існувала */
    boolean update(long id, String title, String author, int year);
}
