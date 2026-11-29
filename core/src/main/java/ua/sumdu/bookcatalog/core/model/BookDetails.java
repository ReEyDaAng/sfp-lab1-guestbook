package ua.sumdu.bookcatalog.core.model;

import java.util.List;

/** Дані сторінки книги: сама книга та її відгуки (новіші зверху). */
public record BookDetails(Book book, List<Comment> comments) {
}
