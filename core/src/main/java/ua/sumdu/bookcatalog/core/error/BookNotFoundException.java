package ua.sumdu.bookcatalog.core.error;

/** Лаб 10: книги з таким id немає (у web-шарі → 404 Not Found). */
public class BookNotFoundException extends NotFoundException {

    public BookNotFoundException(long bookId) {
        super("Книгу з id=" + bookId + " не знайдено");
    }
}
