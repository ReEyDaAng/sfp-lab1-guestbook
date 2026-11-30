package ua.sumdu.bookcatalog.web.ui;

import jakarta.validation.Valid;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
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
import ua.sumdu.bookcatalog.core.error.BusinessRuleViolationException;
import ua.sumdu.bookcatalog.core.error.ValidationException;
import ua.sumdu.bookcatalog.core.model.Book;
import ua.sumdu.bookcatalog.core.model.BookDetails;
import ua.sumdu.bookcatalog.core.model.Comment;
import ua.sumdu.bookcatalog.core.page.Page;
import ua.sumdu.bookcatalog.core.page.PageRequest;
import ua.sumdu.bookcatalog.core.service.CatalogService;
import ua.sumdu.bookcatalog.core.service.CommentService;
import ua.sumdu.bookcatalog.web.config.CatalogProperties;
import ua.sumdu.bookcatalog.web.mail.MailService;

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
        model.addAttribute("activePage", "add");
        return "book-form";
    }

    @PostMapping("/add")
    public String add(@Valid @ModelAttribute("book") BookForm form, BindingResult binding,
                      Model model, RedirectAttributes redirect) {
        model.addAttribute("activePage", "add");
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

    @GetMapping("/{id}")
    public String book(@PathVariable long id, Model model) {
        if (!model.containsAttribute("commentForm")) {
            model.addAttribute("commentForm", new CommentForm());
        }
        fillBookPage(id, model);
        return "book";
    }

    @PostMapping("/{id}/comments")
    public String addComment(@PathVariable long id, @Valid @ModelAttribute("commentForm") CommentForm form,
                             BindingResult binding, Model model, RedirectAttributes redirect) {
        if (binding.hasErrors()) {
            fillBookPage(id, model);
            return "book";
        }
        Comment c = comments.add(id, form.getAuthor(), form.getText());
        log.info("Comment created: id={}, bookId={}, author='{}', length={}", c.id(), c.bookId(), c.author(), c.text().length());
        redirect.addFlashAttribute("flash", new Flash("ok", "flash.commentAdded", c.author()));
        return "redirect:/books/" + id;
    }

    @PostMapping("/{id}/comments/{commentId}/delete")
    public String deleteComment(@PathVariable long id, @PathVariable long commentId, RedirectAttributes redirect) {
        try {
            Comment c = comments.delete(id, commentId);
            log.info("Comment deleted: id={}, bookId={}", c.id(), c.bookId());
            redirect.addFlashAttribute("flash", new Flash("ok", "flash.commentDeleted", c.author()));
        } catch (BusinessRuleViolationException e) {
            redirect.addFlashAttribute("flash", new Flash("error", "flash.commentDeleteDenied", String.valueOf(commentId)));
        }
        return "redirect:/books/" + id;
    }

    private void fillBookPage(long id, Model model) {
        BookDetails details = catalog.getBook(id);
        List<CommentRow> rows = details.comments().stream()
                .map(c -> new CommentRow(c.id(), c.userId(), c.author(), c.text(),
                        LocalDateTime.ofInstant(c.createdAt(), ZONE), comments.canDelete(c)))
                .toList();
        model.addAttribute("book", details.book());
        model.addAttribute("comments", rows);
        model.addAttribute("deleteWindowHours", comments.deleteWindow().toHours());
        model.addAttribute("activePage", "books");
    }
}
