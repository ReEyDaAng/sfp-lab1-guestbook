package ua.sumdu.bookcatalog.web;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.aop.support.AopUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.MockMvc;
import ua.sumdu.bookcatalog.core.service.CommentService;

import java.time.OffsetDateTime;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.httpBasic;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Лаб 10: наскрізний сценарій POST /comments/delete з реальним сервісом і БД (Flyway-дані)
 * та перевірка журналів AOP-аспектів.
 */
@SpringBootTest(properties = "spring.datasource.url=jdbc:h2:mem:delete-flow;DB_CLOSE_DELAY=-1")
@AutoConfigureMockMvc
@ExtendWith(OutputCaptureExtension.class)
class CommentDeleteFlowTest {

    @Autowired MockMvc mvc;
    @Autowired JdbcTemplate jdbc;
    @Autowired CommentService commentService;

    /** created_at відгуку в ISO-8601 (так його отримає клієнт із GET /api/comments/{id}). */
    private String createdAt(long commentId) {
        return jdbc.queryForObject("SELECT created_at FROM comments WHERE id = ?", OffsetDateTime.class, commentId)
                .toInstant().toString();
    }

    @Test
    void serviceIsProxiedByAspects() {
        assertTrue(AopUtils.isAopProxy(commentService));
    }

    @Test
    void ownerDeletesFreshCommentAndAspectLogsIt(CapturedOutput out) throws Exception {
        // відгук 8 (V4__seed_accounts.sql) — reader, 30 хв тому
        mvc.perform(post("/comments/delete").with(httpBasic("reader", "Reader_2026"))
                        .param("bookId", "1").param("commentId", "8").param("createdAt", createdAt(8)))
                .andExpect(status().isNoContent());
        assertEquals(0, jdbc.queryForObject("SELECT COUNT(*) FROM comments WHERE id = 8", Integer.class));
        assertTrue(out.getOut().contains("Calling CommentService.delete(bookId=1, commentId=8)"), out.getOut());
        assertTrue(out.getOut().matches("(?s).*CommentService\\.delete\\(bookId=1, commentId=8\\) finished in \\d+ ms.*"));
        assertTrue(out.getOut().matches("(?s).*CommentService\\.delete\\(\\.\\.\\) took [\\d.,]+ ms \\[ok].*"), "timing aspect");
    }

    @Test
    void realServiceRejectsOldForgedAndInvalidRequests(CapturedOutput out) throws Exception {
        // відгук 1 (V2) — три доби тому
        mvc.perform(post("/comments/delete").with(httpBasic("reader", "Reader_2026"))
                        .param("bookId", "1").param("commentId", "1").param("createdAt", createdAt(1)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").value("Коментар створено більше ніж 24 години тому і не може бути видалений"));
        // клієнт «омолодив» старий відгук
        mvc.perform(post("/comments/delete").with(httpBasic("admin", "Admin_2026"))
                        .param("bookId", "1").param("commentId", "1").param("createdAt", java.time.Instant.now().toString()))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").value("Час створення коментаря (createdAt) не збігається зі збереженим"));
        mvc.perform(post("/comments/delete").with(httpBasic("reader", "Reader_2026"))
                        .param("bookId", "0").param("commentId", "1").param("createdAt", createdAt(1)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").value("Ідентифікатори книги та коментаря мають бути додатними (bookId=0, commentId=1)"));
        mvc.perform(post("/comments/delete").with(httpBasic("admin", "Admin_2026"))
                        .param("bookId", "999").param("commentId", "1").param("createdAt", createdAt(1)))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.error").value("Книгу з id=999 не знайдено"));
        assertTrue(out.getOut().contains("CommentService.delete(bookId=1, commentId=1) failed in"), "aspect logs failures");
        assertTrue(out.getOut().contains("CommentTooOldException"));
    }

    @Test
    void bannedWordsViaApi() throws Exception {
        mvc.perform(post("/api/books/2/comments").with(httpBasic("reader", "Reader_2026"))
                        .contentType("application/json").content("{\"text\":\"Найкраще казино!\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").value("Коментар містить заборонені слова: казино"));
    }
}
