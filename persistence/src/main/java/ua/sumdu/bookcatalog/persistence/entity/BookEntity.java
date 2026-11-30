package ua.sumdu.bookcatalog.persistence.entity;

import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.OneToMany;
import jakarta.persistence.OrderBy;
import jakarta.persistence.Table;

import java.util.ArrayList;
import java.util.List;

/** Книга (таблиця books). Сторона «один» зв'язку One-To-Many з відгуками. */
@Entity
@Table(name = "books")
public class BookEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)   // id генерує БД (GENERATED ALWAYS AS IDENTITY)
    private Long id;

    @Column(nullable = false, length = 200)
    private String title;

    @Column(nullable = false, length = 200)
    private String author;

    @Column(name = "published_year", nullable = false)    // YEAR — ключове слово H2
    private int year;

    /**
     * mappedBy: власник зв'язку — поле CommentEntity.book (зовнішній ключ comments.book_id).
     * CascadeType.ALL + orphanRemoval: відгуки живуть разом із книгою.
     * LAZY: відгуки завантажуються лише при зверненні до колекції.
     */
    @OneToMany(mappedBy = "book", cascade = CascadeType.ALL, orphanRemoval = true, fetch = FetchType.LAZY)
    @OrderBy("createdAt DESC, id DESC")
    private List<CommentEntity> comments = new ArrayList<>();

    protected BookEntity() {   // потрібен JPA
    }

    public BookEntity(String title, String author, int year) {
        this.title = title;
        this.author = author;
        this.year = year;
    }

    /** Підтримка двосторонньої узгодженості зв'язку. */
    public void addComment(CommentEntity comment) {
        comments.add(comment);
        comment.setBook(this);
    }

    /** Лаб 9: редагування книги — зміна полів керованої сутності, UPDATE виконає Hibernate. */
    public void update(String title, String author, int year) {
        this.title = title;
        this.author = author;
        this.year = year;
    }

    public Long getId() {
        return id;
    }

    public String getTitle() {
        return title;
    }

    public String getAuthor() {
        return author;
    }

    public int getYear() {
        return year;
    }

    public List<CommentEntity> getComments() {
        return comments;
    }
}
