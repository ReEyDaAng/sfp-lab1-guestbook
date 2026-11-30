package ua.sumdu.bookcatalog.persistence;

import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;
import ua.sumdu.bookcatalog.core.error.NotFoundException;
import ua.sumdu.bookcatalog.core.model.Comment;
import ua.sumdu.bookcatalog.core.model.CommentWithBook;
import ua.sumdu.bookcatalog.core.port.CommentRepositoryPort;
import ua.sumdu.bookcatalog.persistence.entity.BookEntity;
import ua.sumdu.bookcatalog.persistence.entity.CommentEntity;
import ua.sumdu.bookcatalog.persistence.entity.UserEntity;
import ua.sumdu.bookcatalog.persistence.repository.BookRepository;
import ua.sumdu.bookcatalog.persistence.repository.CommentRepository;
import ua.sumdu.bookcatalog.persistence.repository.UserRepository;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

/** Лаб 8: адаптер порту CommentRepositoryPort на Spring Data JPA. */
@Repository
@Transactional(readOnly = true)
public class JpaCommentRepository implements CommentRepositoryPort {

    private final CommentRepository comments;
    private final BookRepository books;
    private final UserRepository users;

    public JpaCommentRepository(CommentRepository comments, BookRepository books, UserRepository users) {
        this.comments = comments;
        this.books = books;
        this.users = users;
    }

    @Override
    public List<Comment> findByBookId(long bookId) {
        return comments.findByBookId(bookId).stream().map(Mappers::toComment).toList();
    }

    @Override
    public Optional<Comment> findById(long id) {
        return comments.findById(id).map(Mappers::toComment);
    }

    @Override
    public List<CommentWithBook> findByUserId(long userId) {
        return comments.findByUserId(userId).stream()
                .map(c -> new CommentWithBook(Mappers.toComment(c), Mappers.toBook(c.getBook())))
                .toList();
    }

    /**
     * Двосторонній зв'язок: відгук додається в колекції книги й користувача (helper-методи
     * встановлюють і зворотне посилання). Книга та користувач уже в контексті персистентності
     * транзакції сервісу, тому findById тут не звертається до БД.
     */
    @Override
    @Transactional
    public Comment add(long bookId, long userId, String text, Instant createdAt) {
        BookEntity book = books.findById(bookId)
                .orElseThrow(() -> new NotFoundException("Book " + bookId + " not found"));
        UserEntity user = users.findById(userId)
                .orElseThrow(() -> new NotFoundException("User " + userId + " not found"));
        CommentEntity comment = new CommentEntity(text, createdAt);
        book.addComment(comment);
        user.addComment(comment);
        return Mappers.toComment(comments.save(comment));
    }

    /** Без явного UPDATE: змінюємо поле керованої сутності, Hibernate запише зміну під час commit. */
    @Override
    @Transactional
    public boolean updateText(long id, String text) {
        return comments.findById(id).map(c -> {
            c.setText(text);
            return true;
        }).orElse(false);
    }

    /** Лаб 10: видалення лише в межах указаної книги. */
    @Override
    @Transactional
    public boolean delete(long bookId, long commentId) {
        return comments.findById(commentId)
                .filter(c -> c.getBook().getId() == bookId)   // id проксі книги відомий без SELECT
                .map(c -> {
                    comments.delete(c);
                    return true;
                }).orElse(false);
    }

    @Override
    @Transactional
    public boolean delete(long id) {
        return comments.findById(id).map(c -> {
            comments.delete(c);
            return true;
        }).orElse(false);
    }
}
