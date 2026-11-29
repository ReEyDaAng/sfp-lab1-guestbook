package ua.sumdu.bookcatalog.web.api;

import jakarta.servlet.http.HttpServletResponse;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import ua.sumdu.bookcatalog.core.service.CatalogService;

/**
 * HTML-представлення сторінки книги: той самий шлях /books/{id}, але produces=text/html.
 * Spring MVC обирає між цим методом і BooksController#book за заголовком Accept.
 * {@code @Controller} (не @RestController): рядок, що повертається, — це ім'я view, а не тіло відповіді.
 */
@Controller
public class BookPageController {

    private final CatalogService catalog;

    public BookPageController(CatalogService catalog) {
        this.catalog = catalog;
    }

    @GetMapping(value = "/books/{id}", produces = MediaType.TEXT_HTML_VALUE)
    public String page(@PathVariable long id, HttpServletResponse response) {
        catalog.getBook(BooksController.positive(id, "Book id")); // 404 ще до віддачі HTML
        response.setHeader("Vary", "Accept"); // одна адреса — два представлення (HTML і JSON)
        return "forward:/book.html";
    }
}
