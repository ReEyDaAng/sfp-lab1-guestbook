package ua.sumdu.bookcatalog.core.model;

/** Відгук разом із книгою, до якої він написаний (сторінка коментарів користувача). */
public record CommentWithBook(Comment comment, Book book) {
}
