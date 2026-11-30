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

/** Користувач (таблиця users). Сторона «один» зв'язку One-To-Many з відгуками. */
@Entity
@Table(name = "users")
public class UserEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true, length = 64)
    private String username;

    /** Хеш пароля для майбутньої автентифікації; для користувачів, створених через форму відгуку, — NULL. */
    @Column(length = 100)
    private String password;

    @Column(nullable = false, length = 20)
    private String role;

    // ---------- Лаб 9 (V3__security.sql) ----------

    @Column(unique = true, length = 254)
    private String email;

    /** false — реєстрацію не підтверджено; Spring Security не пустить такого користувача (DisabledException). */
    @Column(nullable = false)
    private boolean enabled = true;

    @Column(name = "confirmation_code", unique = true, length = 64)
    private String confirmationCode;

    @OneToMany(mappedBy = "user", cascade = CascadeType.ALL, orphanRemoval = true, fetch = FetchType.LAZY)
    @OrderBy("createdAt DESC, id DESC")
    private List<CommentEntity> comments = new ArrayList<>();

    protected UserEntity() {
    }

    public UserEntity(String username, String role) {
        this.username = username;
        this.role = role;
    }

    /** Лаб 9: зареєстрований користувач; password — уже хеш (хешує core через порт PasswordHasher). */
    public UserEntity(String username, String email, String passwordHash, String role, boolean enabled, String confirmationCode) {
        this(username, role);
        this.email = email;
        this.password = passwordHash;
        this.enabled = enabled;
        this.confirmationCode = confirmationCode;
    }

    /** Підтвердження e-mail: обліковий запис активується, одноразовий код видаляється (dirty checking → UPDATE). */
    public void confirm() {
        this.enabled = true;
        this.confirmationCode = null;
    }

    public void addComment(CommentEntity comment) {
        comments.add(comment);
        comment.setUser(this);
    }

    public Long getId() {
        return id;
    }

    public String getUsername() {
        return username;
    }

    public String getPassword() {
        return password;
    }

    public String getRole() {
        return role;
    }

    public List<CommentEntity> getComments() {
        return comments;
    }

    public String getEmail() {
        return email;
    }

    public boolean isEnabled() {
        return enabled;
    }

    public String getConfirmationCode() {
        return confirmationCode;
    }
}
