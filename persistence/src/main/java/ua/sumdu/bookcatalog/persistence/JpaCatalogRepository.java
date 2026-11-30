package ua.sumdu.bookcatalog.persistence;

import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;
import ua.sumdu.bookcatalog.core.model.Book;
import ua.sumdu.bookcatalog.core.page.Page;
import ua.sumdu.bookcatalog.core.page.PageRequest;
import ua.sumdu.bookcatalog.core.port.CatalogRepositoryPort;
import ua.sumdu.bookcatalog.persistence.entity.BookEntity;
import ua.sumdu.bookcatalog.persistence.repository.BookRepository;

import java.util.Optional;

/**
 * Лаб 8: адаптер порту CatalogRepositoryPort на Spring Data JPA.
 * Жодного SQL чи JDBC: запити генерує Hibernate за сутністю BookEntity і назвами методів BookRepository.
 */
@Repository
@Transactional(readOnly = true)   // запити — у read-only транзакції (Hibernate не перевіряє «брудні» сутності)
public class JpaCatalogRepository implements CatalogRepositoryPort {

    private final BookRepository books;

    public JpaCatalogRepository(BookRepository books) {
        this.books = books;
    }

    @Override
    public Page<Book> search(String query, PageRequest request) {
        org.springframework.data.domain.PageRequest pageable =
                org.springframework.data.domain.PageRequest.of(request.page() - 1, request.size(), sort(request));
        org.springframework.data.domain.Page<BookEntity> page = query == null
                ? books.findAll(pageable)
                : books.findByTitleContainingIgnoreCaseOrAuthorContainingIgnoreCase(query, query, pageable);
        return Page.of(page.map(Mappers::toBook).getContent(), request, page.getTotalElements());
    }

    @Override
    public Optional<Book> findById(long id) {
        return books.findById(id).map(Mappers::toBook);
    }

    @Override
    @Transactional
    public Book add(String title, String author, int year) {
        return Mappers.toBook(books.save(new BookEntity(title, author, year)));
    }

    /** CascadeType.ALL на BookEntity.comments: разом із книгою Hibernate видаляє всі її відгуки. */
    @Override
    @Transactional
    public boolean delete(long id) {
        return books.findById(id).map(book -> {
            books.delete(book);
            return true;
        }).orElse(false);
    }

    /** Лаб 9: редагування — dirty checking, без явного UPDATE. */
    @Override
    @Transactional
    public boolean update(long id, String title, String author, int year) {
        return books.findById(id).map(book -> {
            book.update(title, author, year);
            return true;
        }).orElse(false);
    }

    /** Поле сортування з білого списку enum → властивість сутності; id — стабільний другий ключ. */
    private static Sort sort(PageRequest request) {
        String property = switch (request.sortField()) {
            case TITLE -> "title";
            case AUTHOR -> "author";
            case YEAR -> "year";
        };
        Sort.Direction direction = request.ascending() ? Sort.Direction.ASC : Sort.Direction.DESC;
        return Sort.by(direction, property).and(Sort.by("id"));
    }
}
