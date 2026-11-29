package ua.sumdu.bookcatalog.core.port;

import ua.sumdu.bookcatalog.core.model.Comment;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

/** Вихідний порт: зберігання відгуків. Реалізується в модулі persistence. */
public interface CommentRepositoryPort {

    /** Відгуки до книги, новіші зверху. */
    List<Comment> findByBookId(long bookId);

    Optional<Comment> findById(long id);

    /** Зберігає відгук і повертає його з ідентифікатором, згенерованим сховищем. */
    Comment add(long bookId, String author, String text, Instant createdAt);

    /** Замінює текст відгуку. @return true, якщо запис існував */
    boolean updateText(long id, String text);

    /** @return true, якщо запис існував і був видалений */
    boolean delete(long id);
}
