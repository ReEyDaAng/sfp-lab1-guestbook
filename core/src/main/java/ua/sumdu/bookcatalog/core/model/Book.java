package ua.sumdu.bookcatalog.core.model;

/** Книга каталогу. */
public record Book(long id, String title, String author, int year) {
}
