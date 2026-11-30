package ua.sumdu.bookcatalog.persistence.repository;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import ua.sumdu.bookcatalog.persistence.entity.BookEntity;

/** Spring Data генерує реалізацію: CRUD з JpaRepository + запит із назви методу. */
public interface BookRepository extends JpaRepository<BookEntity, Long> {

    /** WHERE lower(title) LIKE %q% OR lower(author) LIKE %q% (символи % і _ у q екрануються) + ORDER BY / LIMIT / OFFSET з Pageable. */
    Page<BookEntity> findByTitleContainingIgnoreCaseOrAuthorContainingIgnoreCase(String title, String author, Pageable pageable);
}
