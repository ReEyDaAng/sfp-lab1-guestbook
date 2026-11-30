package ua.sumdu.bookcatalog.core.port;

import ua.sumdu.bookcatalog.core.model.Comment;
import ua.sumdu.bookcatalog.core.model.CommentWithBook;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

/** Вихідний порт: зберігання відгуків. Реалізується в модулі persistence. */
public interface CommentRepositoryPort {

    /** Відгуки до книги, новіші зверху. */
    List<Comment> findByBookId(long bookId);

    Optional<Comment> findById(long id);

    /** Лаб 8: відгуки користувача разом із книгами, новіші зверху. */
    List<CommentWithBook> findByUserId(long userId);

    /** Зберігає відгук користувача до книги і повертає його з ідентифікатором, згенерованим сховищем. */
    Comment add(long bookId, long userId, String text, Instant createdAt);

    /** Замінює текст відгуку. @return true, якщо запис існував */
    boolean updateText(long id, String text);

    /** @return true, якщо запис існував і був видалений */
    boolean delete(long id);

    /** Лаб 10: видаляє відгук, лише якщо він належить указаній книзі. @return true, якщо видалено */
    boolean delete(long bookId, long commentId);
}
