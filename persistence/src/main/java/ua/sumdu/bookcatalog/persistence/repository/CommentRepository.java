package ua.sumdu.bookcatalog.persistence.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import ua.sumdu.bookcatalog.persistence.entity.CommentEntity;

import java.util.List;

public interface CommentRepository extends JpaRepository<CommentEntity, Long> {

    /**
     * Відгуки користувача. JOIN FETCH завантажує книгу й автора одним SELECT —
     * без нього кожен LAZY-проксі book спричинив би окремий запит (проблема N+1).
     */
    @Query("""
            select c from CommentEntity c
              join fetch c.book
              join fetch c.user
            where c.user.id = :userId
            order by c.createdAt desc, c.id desc""")
    List<CommentEntity> findByUserId(@Param("userId") Long userId);

    /** Відгуки книги разом з авторами, новіші зверху. */
    @Query("""
            select c from CommentEntity c
              join fetch c.user
            where c.book.id = :bookId
            order by c.createdAt desc, c.id desc""")
    List<CommentEntity> findByBookId(@Param("bookId") Long bookId);
}
