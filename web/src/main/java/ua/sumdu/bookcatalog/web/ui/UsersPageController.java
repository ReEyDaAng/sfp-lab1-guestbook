package ua.sumdu.bookcatalog.web.ui;

import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import ua.sumdu.bookcatalog.core.model.User;
import ua.sumdu.bookcatalog.core.service.CommentService;
import ua.sumdu.bookcatalog.core.service.UserService;

import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.List;

/**
 * Лаб 8: сторінка відгуків користувача. Контролер працює лише із сервісами core —
 * жодного JDBC чи JPA: дані приходять з JpaCommentRepository через порт CommentRepositoryPort.
 */
@Controller
@RequestMapping("/users")
public class UsersPageController {

    private static final ZoneId ZONE = ZoneId.systemDefault();

    private final UserService users;
    private final CommentService comments;

    public UsersPageController(UserService users, CommentService comments) {
        this.users = users;
        this.comments = comments;
    }

    /** Рядок таблиці: відгук + книга, до якої він написаний. */
    public record UserCommentRow(long id, long bookId, String bookTitle, String bookAuthor,
                                 String text, LocalDateTime createdAt) {
    }

    /** GET /users/{id}/comments → templates/user-comments.html; невідомий id → 404 (UiExceptionHandler). */
    @GetMapping("/{id}/comments")
    public String userComments(@PathVariable long id, Model model) {
        User user = users.findById(id);
        List<UserCommentRow> rows = comments.getCommentsByUser(id).stream()
                .map(cb -> new UserCommentRow(cb.comment().id(), cb.book().id(), cb.book().title(),
                        cb.book().author(), cb.comment().text(),
                        LocalDateTime.ofInstant(cb.comment().createdAt(), ZONE)))
                .toList();
        model.addAttribute("username", user.username());
        model.addAttribute("role", user.role());
        model.addAttribute("comments", rows);
        model.addAttribute("activePage", "users");
        return "user-comments";
    }
}
