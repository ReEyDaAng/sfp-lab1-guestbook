package ua.sumdu.bookcatalog.persistence;

import ua.sumdu.bookcatalog.core.model.Book;
import ua.sumdu.bookcatalog.core.model.Comment;
import ua.sumdu.bookcatalog.core.model.User;
import ua.sumdu.bookcatalog.core.model.UserAccount;
import ua.sumdu.bookcatalog.persistence.entity.BookEntity;
import ua.sumdu.bookcatalog.persistence.entity.CommentEntity;
import ua.sumdu.bookcatalog.persistence.entity.UserEntity;

/**
 * Перетворення JPA-сутностей на незмінні моделі core. Сутності не виходять за межі persistence,
 * тож web і core нічого не знають про Hibernate-проксі та ліниві колекції.
 */
final class Mappers {

    private Mappers() {
    }

    static Book toBook(BookEntity e) {
        return new Book(e.getId(), e.getTitle(), e.getAuthor(), e.getYear());
    }

    static User toUser(UserEntity e) {
        return new User(e.getId(), e.getUsername(), e.getRole());
    }

    /** Лаб 9: хеш пароля виходить з persistence лише в цьому записі — для перевірки під час входу. */
    static UserAccount toAccount(UserEntity e) {
        return new UserAccount(e.getId(), e.getUsername(), e.getEmail(), e.getPassword(), e.getRole(), e.isEnabled());
    }

    /** getBook().getId() не ініціалізує LAZY-проксі книги: id відомий із зовнішнього ключа. */
    static Comment toComment(CommentEntity e) {
        return new Comment(e.getId(), e.getBook().getId(), e.getUser().getId(),
                e.getUser().getUsername(), e.getText(), e.getCreatedAt());
    }
}
