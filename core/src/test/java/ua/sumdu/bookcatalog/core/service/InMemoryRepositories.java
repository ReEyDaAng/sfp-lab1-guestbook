package ua.sumdu.bookcatalog.core.service;

import ua.sumdu.bookcatalog.core.model.Book;
import ua.sumdu.bookcatalog.core.model.Comment;
import ua.sumdu.bookcatalog.core.page.Page;
import ua.sumdu.bookcatalog.core.page.PageRequest;
import ua.sumdu.bookcatalog.core.port.CatalogRepositoryPort;
import ua.sumdu.bookcatalog.core.port.CommentRepositoryPort;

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
    private long nextCommentId = 1;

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
        public Comment add(long bookId, String author, String text, Instant createdAt) {
            Comment c = new Comment(nextCommentId++, bookId, author, text, createdAt);
            comments.put(c.id(), c);
            return c;
        }

        @Override
        public boolean updateText(long id, String text) {
            Comment c = comments.get(id);
            if (c == null) return false;
            comments.put(id, new Comment(c.id(), c.bookId(), c.author(), text, c.createdAt()));
            return true;
        }

        @Override
        public boolean delete(long id) {
            return comments.remove(id) != null;
        }
    };
}
