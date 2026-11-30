package ua.sumdu.bookcatalog.web;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import ua.sumdu.bookcatalog.core.error.BookNotFoundException;
import ua.sumdu.bookcatalog.core.error.CommentTooOldException;
import ua.sumdu.bookcatalog.core.error.InvalidCommentDeleteException;
import ua.sumdu.bookcatalog.core.model.Actor;
import ua.sumdu.bookcatalog.core.service.CommentService;

import java.time.Instant;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Лаб 10: інтеграційний тест web-рівня. Піднімається повний контекст Spring (контролери, безпека,
 * GlobalApiExceptionHandler), а CommentService замінено мок-об'єктом (@MockitoBean): так перевіряється
 * саме перетворення винятків core на HTTP-відповіді, незалежно від БД і правил сервісу.
 */
@SpringBootTest(classes = BookCatalogApplication.class,
        properties = "spring.datasource.url=jdbc:h2:mem:delete-it;DB_CLOSE_DELAY=-1")
@AutoConfigureMockMvc
class CommentDeleteExceptionIT {

    private static final String TOO_OLD = "Коментар створено більше ніж 24 години тому і не може бути видалений";

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private CommentService commentService;

    @Test
    void tooOldCommentGives400WithErrorMessage() throws Exception {
        doThrow(new CommentTooOldException(TOO_OLD))
                .when(commentService).delete(eq(1L), eq(2L), any(Instant.class), any(Actor.class));

        mockMvc.perform(post("/comments/delete").with(user("reader").roles("USER"))
                        .param("bookId", "1")
                        .param("commentId", "2")
                        .param("createdAt", "2024-01-01T00:00:00Z"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").value(TOO_OLD));

        verify(commentService).delete(1L, 2L, Instant.parse("2024-01-01T00:00:00Z"), Actor.user("reader"));
    }

    @Test
    void invalidDataGives400() throws Exception {
        doThrow(new InvalidCommentDeleteException("Не вказано час створення коментаря (createdAt)"))
                .when(commentService).delete(eq(1L), eq(2L), isNull(), any(Actor.class));

        mockMvc.perform(post("/comments/delete").with(user("reader").roles("USER"))
                        .param("bookId", "1").param("commentId", "2"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").value("Не вказано час створення коментаря (createdAt)"));
    }

    @Test
    void unknownBookGives404() throws Exception {
        doThrow(new BookNotFoundException(99))
                .when(commentService).delete(eq(99L), eq(2L), any(Instant.class), any(Actor.class));

        mockMvc.perform(post("/comments/delete").with(user("admin").roles("ADMIN"))
                        .param("bookId", "99").param("commentId", "2").param("createdAt", "2026-11-30T10:00:00Z"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.error").value("Книгу з id=99 не знайдено"));
    }

    @Test
    void validRequestGives204() throws Exception {
        mockMvc.perform(post("/comments/delete").with(user("reader").roles("USER"))
                        .param("bookId", "1").param("commentId", "2").param("createdAt", "2026-11-30T10:00:00Z"))
                .andExpect(status().isNoContent());
        verify(commentService).delete(1L, 2L, Instant.parse("2026-11-30T10:00:00Z"), Actor.user("reader"));
    }

    @Test
    void malformedRequestIsRejectedBeforeService() throws Exception {
        mockMvc.perform(post("/comments/delete").with(user("reader").roles("USER"))
                        .param("bookId", "abc").param("commentId", "2"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400));          // ApiError: тип параметра
        mockMvc.perform(post("/comments/delete").param("bookId", "1").param("commentId", "2"))
                .andExpect(status().isUnauthorized());               // без автентифікації
        verifyNoInteractions(commentService);
    }
}
