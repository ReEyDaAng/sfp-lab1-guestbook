package ua.sumdu.bookcatalog.core.service;

import ua.sumdu.bookcatalog.core.model.Book;
import ua.sumdu.bookcatalog.core.model.Comment;
import ua.sumdu.bookcatalog.core.model.CommentWithBook;
import ua.sumdu.bookcatalog.core.model.User;
import ua.sumdu.bookcatalog.core.page.Page;
import ua.sumdu.bookcatalog.core.page.PageRequest;
import ua.sumdu.bookcatalog.core.port.CatalogRepositoryPort;
import ua.sumdu.bookcatalog.core.port.CommentRepositoryPort;
import ua.sumdu.bookcatalog.core.port.UserRepositoryPort;

import java.time.Instant;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/** Фейкові реалізації портів у пам'яті: сервіси тестуються без БД, бо залежать лише від інтерфейсів. */
class InMemoryRepositories {

    final Map<Long, Book> books = new LinkedHashMap<>();
    final Map<Long, Comment> comments = new LinkedHashMap<>();
    final Map<Long, User> users = new LinkedHashMap<>();
    private long nextCommentId = 1;
    private long nextUserId = 1;

    final UserRepositoryPort userRepo = new UserRepositoryPort() {
        @Override
        public Optional<User> findById(long id) {
            return Optional.ofNullable(users.get(id));
        }

        @Override
        public Optional<User> findByUsername(String username) {
            return users.values().stream().filter(u -> u.username().equals(username)).findFirst();
        }

        @Override
        public User add(String username, String role) {
            User u = new User(nextUserId++, username, role);
            users.put(u.id(), u);
            return u;
        }
    };

    final CatalogRepositoryPort catalog = new CatalogRepositoryPort() {
        @Override
        public Page<Book> search(String query, PageRequest request) {
            List<Book> all = new ArrayList<>(books.values());
            return Page.of(all, request, all.size());
        }

        @Override
        public Optional<Book> findById(long id) {
            return Optional.ofNullable(books.get(id));
        }

        @Override
        public Book add(String title, String author, int year) {
            long id = books.keySet().stream().mapToLong(Long::longValue).max().orElse(0) + 1;
            Book b = new Book(id, title, author, year);
            books.put(id, b);
            return b;
        }

        @Override
        public boolean delete(long id) {
            comments.values().removeIf(c -> c.bookId() == id);
            return books.remove(id) != null;
        }
    };

    final CommentRepositoryPort commentRepo = new CommentRepositoryPort() {
        @Override
        public List<Comment> findByBookId(long bookId) {
            return comments.values().stream().filter(c -> c.bookId() == bookId)
                    .sorted(Comparator.comparing(Comment::createdAt).reversed()).toList();
        }

        @Override
        public Optional<Comment> findById(long id) {
            return Optional.ofNullable(comments.get(id));
        }

        @Override
        public List<CommentWithBook> findByUserId(long userId) {
            return comments.values().stream().filter(c -> c.userId() == userId)
                    .sorted(Comparator.comparing(Comment::createdAt).reversed())
                    .map(c -> new CommentWithBook(c, books.get(c.bookId()))).toList();
        }

        @Override
        public Comment add(long bookId, long userId, String text, Instant createdAt) {
            Comment c = new Comment(nextCommentId++, bookId, userId, users.get(userId).username(), text, createdAt);
            comments.put(c.id(), c);
            return c;
        }

        @Override
        public boolean updateText(long id, String text) {
            Comment c = comments.get(id);
            if (c == null) return false;
            comments.put(id, new Comment(c.id(), c.bookId(), c.userId(), c.author(), text, c.createdAt()));
            return true;
        }

        @Override
        public boolean delete(long id) {
            return comments.remove(id) != null;
        }
    };
}
