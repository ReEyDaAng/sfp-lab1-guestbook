package ua.sumdu.bookcatalog.web.mail;

import org.junit.jupiter.api.Test;

import java.util.HashMap;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Модульний тест шаблону new_book.ftl без контексту Spring. */
class EmailTemplateProcessorTest {

    private final EmailTemplateProcessor processor =
            new EmailTemplateProcessor(new EmailFreemarkerConfig().freemarkerEmailConfig());

    private static Map<String, Object> model(String title, int year) {
        Map<String, Object> m = new HashMap<>();
        m.put("title", title);
        m.put("author", "Іван Котляревський");
        m.put("year", year);
        m.put("added", "2026-11-29 23:10");
        m.put("currentYear", 2026);
        m.put("bookUrl", "http://localhost:8081/books/19");
        m.put("logoUrl", "https://example.org/logo.png");
        return m;
    }

    @Test
    void rendersVariablesLayoutAndRareBlock() {
        String html = processor.process("new_book.ftl", model("Енеїда", 1798));
        assertTrue(html.contains("Енеїда") && html.contains("Іван Котляревський"));
        assertTrue(html.contains("<b>1798</b>"), "number without grouping separators");
        assertTrue(html.contains("Раритетне видання!"));
        assertTrue(html.contains("Книзі вже 228 р."));
        assertTrue(html.contains("Додано: 2026-11-29 23:10"));
        assertTrue(html.contains("src=\"https://example.org/logo.png\""), "header.ftl included");
        assertTrue(html.contains("BookApp &copy;"), "footer.ftl included");
    }

    @Test
    void modernBookHasNoRareBlock() {
        String html = processor.process("new_book.ftl", model("Clean Code", 2008));
        assertFalse(html.contains("Раритетне видання"));
    }

    @Test
    void htmlInDataIsEscaped() {
        String html = processor.process("new_book.ftl", model("<script>alert(1)</script>", 2020));
        assertFalse(html.contains("<script>"));
        assertTrue(html.contains("&lt;script&gt;alert(1)&lt;/script&gt;"));
    }
}
