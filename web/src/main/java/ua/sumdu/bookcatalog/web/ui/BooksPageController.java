package ua.sumdu.bookcatalog.web.ui;

import jakarta.validation.Valid;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;
import ua.sumdu.bookcatalog.core.error.InappropriateCommentException;
import ua.sumdu.bookcatalog.core.error.ValidationException;
import ua.sumdu.bookcatalog.core.model.Actor;
import ua.sumdu.bookcatalog.core.model.Book;
import ua.sumdu.bookcatalog.core.model.BookDetails;
import ua.sumdu.bookcatalog.core.model.Comment;
import ua.sumdu.bookcatalog.core.page.Page;
import ua.sumdu.bookcatalog.core.page.PageRequest;
import ua.sumdu.bookcatalog.core.service.CatalogService;
import ua.sumdu.bookcatalog.core.service.CommentService;
import ua.sumdu.bookcatalog.web.config.CatalogProperties;
import ua.sumdu.bookcatalog.web.mail.MailService;
import ua.sumdu.bookcatalog.web.security.Actors;

import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.List;

/**
 * MVC-контролер сторінок каталогу (серверний рендеринг Thymeleaf).
 * Методи кладуть дані в Model і повертають ім'я представлення: "books" → templates/books.html.
 * Після успішного POST — redirect (шаблон Post/Redirect/Get) із flash-повідомленням.
 */
@Controller
@RequestMapping("/books")
public class BooksPageController {

    private static final Logger log = LoggerFactory.getLogger(BooksPageController.class);
    private static final ZoneId ZONE = ZoneId.systemDefault();

    private final CatalogService catalog;
    private final CommentService comments;
    private final CatalogProperties props;
    private final MailService mailService;

    public BooksPageController(CatalogService catalog, CommentService comments, CatalogProperties props,
                               MailService mailService) {
        this.catalog = catalog;
        this.comments = comments;
        this.props = props;
        this.mailService = mailService;
    }

    /** Повідомлення для наступної сторінки після redirect: ключ локалізації + аргумент. */
    public record Flash(String type, String key, String arg) {
    }

    /** Рядок списку відгуків для шаблону: час у локальній зоні, ознака «ще можна видалити». */
    public record CommentRow(long id, long userId, String author, String text, LocalDateTime createdAt, boolean deletable) {
    }

    // ---------- список книг ----------

    @GetMapping
    public String list(@RequestParam(required = false) String q,
                       @RequestParam(required = false) Integer page,
                       @RequestParam(required = false) String sort,
                       Model model) {
        Page<Book> result = catalog.search(q, PageRequest.of(page, props.defaultPageSize(), sort));
        model.addAttribute("books", result.items());
        model.addAttribute("page", result);
        model.addAttribute("q", q == null ? "" : q.strip());
        model.addAttribute("sort", sort == null ? "title" : sort);
        model.addAttribute("activePage", "books");
        return "books";
    }

    // ---------- форма додавання книги ----------

    @GetMapping("/add")
    public String addForm(Model model) {
        model.addAttribute("book", new BookForm());
        formMode(model, null);
        return "book-form";
    }

    @PostMapping("/add")
    public String add(@Valid @ModelAttribute("book") BookForm form, BindingResult binding,
                      Model model, RedirectAttributes redirect) {
        formMode(model, null);
        if (binding.hasErrors()) {
            return "book-form"; // та сама форма з введеними значеннями та помилками полів
        }
        Book book;
        try {
            book = catalog.addBook(form.getTitle(), form.getAuthor(), form.getYear());
        } catch (ValidationException e) {   // правило домену, якого не перевіряє форма (рік у майбутньому)
            binding.reject("book.rejected", new Object[]{e.getMessage()}, e.getMessage());
            return "book-form";
        }
        log.info("Book created: id={}, title='{}', author='{}', year={}", book.id(), book.title(), book.author(), book.year());

        // Лаб 7: лист-сповіщення (FreeMarker + SMTP); збій пошти не скасовує збереження книги
        MailService.Result mail = mailService.sendNewBookEmail(book);
        String key = switch (mail) {
            case SENT -> "flash.bookAdded.mailSent";
            case SKIPPED -> "flash.bookAdded.mailSkipped";
            case FAILED -> "flash.bookAdded.mailFailed";
        };
        redirect.addFlashAttribute("flash", new Flash(mail == MailService.Result.FAILED ? "error" : "ok", key, book.title()));
        return "redirect:/books/" + book.id();
    }

    // ---------- сторінка книги з відгуками ----------

    // ---------- Лаб 9: редагування й видалення книги (лише ADMIN: SecurityConfig + @RolesAllowed у core) ----------

    @GetMapping("/{id}/edit")
    public String editForm(@PathVariable long id, Model model) {
        Book b = catalog.getBook(id).book();
        BookForm form = new BookForm();
        form.setTitle(b.title());
        form.setAuthor(b.author());
        form.setYear(b.year());
        model.addAttribute("book", form);
        formMode(model, id);
        return "book-form";
    }

    @PostMapping("/{id}/edit")
    public String edit(@PathVariable long id, @Valid @ModelAttribute("book") BookForm form, BindingResult binding,
                       Model model, RedirectAttributes redirect) {
        formMode(model, id);
        if (binding.hasErrors()) {
            return "book-form";
        }
        Book book;
        try {
            book = catalog.updateBook(id, form.getTitle(), form.getAuthor(), form.getYear());
        } catch (ValidationException e) {
            binding.reject("book.rejected", new Object[]{e.getMessage()}, e.getMessage());
            return "book-form";
        }
        log.info("Book updated: id={}, title='{}'", book.id(), book.title());
        redirect.addFlashAttribute("flash", new Flash("ok", "flash.bookUpdated", book.title()));
        return "redirect:/books/" + id;
    }

    @PostMapping("/{id}/delete")
    public String deleteBook(@PathVariable long id, RedirectAttributes redirect) {
        String title = catalog.getBook(id).book().title();
        catalog.deleteBook(id);
        log.info("Book deleted: id={}, title='{}' (comments removed by cascade)", id, title);
        redirect.addFlashAttribute("flash", new Flash("ok", "flash.bookDeleted", title));
        return "redirect:/books";
    }

    /** Одна форма book-form.html для додавання й редагування. */
    private static void formMode(Model model, Long editId) {
        model.addAttribute("activePage", editId == null ? "add" : "books");
        model.addAttribute("editId", editId);
        model.addAttribute("formAction", editId == null ? "/books/add" : "/books/" + editId + "/edit");
    }

    @GetMapping("/{id}")
    public String book(@PathVariable long id, Model model, Authentication auth) {
        if (!model.containsAttribute("commentForm")) {
            model.addAttribute("commentForm", new CommentForm());
        }
        fillBookPage(id, model, Actors.of(auth));
        return "book";
    }

    @PostMapping("/{id}/comments")
    public String addComment(@PathVariable long id, @Valid @ModelAttribute("commentForm") CommentForm form,
                             BindingResult binding, Model model, RedirectAttributes redirect, Authentication auth) {
        if (binding.hasErrors()) {
            fillBookPage(id, model, Actors.of(auth));
            return "book";
        }
        Comment c;
        try {
            c = comments.add(id, auth.getName(), form.getText());   // лаб 9: автор — поточний користувач
        } catch (InappropriateCommentException e) {             // лаб 10: заборонені слова → помилка поля форми
            binding.rejectValue("text", "comment.inappropriate", new Object[]{String.join(", ", e.words())}, e.getMessage());
            fillBookPage(id, model, Actors.of(auth));
            return "book";
        }
        log.info("Comment created: id={}, bookId={}, author='{}', length={}", c.id(), c.bookId(), c.author(), c.text().length());
        redirect.addFlashAttribute("flash", new Flash("ok", "flash.commentAdded", c.author()));
        return "redirect:/books/" + id;
    }

    @PostMapping("/{id}/comments/{commentId}/delete")
    public String deleteComment(@PathVariable long id, @PathVariable long commentId, RedirectAttributes redirect,
                                Authentication auth) {
        // чужий відгук → ForbiddenException → 403; старий відгук → CommentTooOldException → UiExceptionHandler → /oops
        Comment c = comments.delete(id, commentId, Actors.of(auth));
        log.info("Comment deleted: id={}, bookId={}", c.id(), c.bookId());
        redirect.addFlashAttribute("flash", new Flash("ok", "flash.commentDeleted", c.author()));
        return "redirect:/books/" + id;
    }

    private void fillBookPage(long id, Model model, Actor actor) {
        BookDetails details = catalog.getBook(id);
        List<CommentRow> rows = details.comments().stream()
                .map(c -> new CommentRow(c.id(), c.userId(), c.author(), c.text(),
                        LocalDateTime.ofInstant(c.createdAt(), ZONE), comments.canDelete(c, actor)))
                .toList();
        model.addAttribute("book", details.book());
        model.addAttribute("comments", rows);
        model.addAttribute("deleteWindowHours", comments.deleteWindow().toHours());
        model.addAttribute("activePage", "books");
    }
}
