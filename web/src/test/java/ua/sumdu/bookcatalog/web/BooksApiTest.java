package ua.sumdu.bookcatalog.web;

import org.junit.jupiter.api.Test;
import org.springframework.security.test.context.support.WithMockUser;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import static org.hamcrest.Matchers.containsString;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** HTTP-контракти через MockMvc: повний контекст Spring, але без реального порту. */
@SpringBootTest(properties = "spring.datasource.url=jdbc:h2:mem:api-test;DB_CLOSE_DELAY=-1")
@AutoConfigureMockMvc
@WithMockUser(username = "admin", roles = "ADMIN")   // лаб 9: API лише для автентифікованих
class BooksApiTest {

    @Autowired
    private MockMvc mvc;

    @Test
    void listUsesDefaultPageSizeFromProperties() throws Exception {
        mvc.perform(get("/api/books").param("sort", "year,desc"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.size").value(10))
                .andExpect(jsonPath("$.totalItems").value(18))
                .andExpect(jsonPath("$.items[0].title").value("Effective Java"));
    }

    @Test
    void invalidParametersGive400InUnifiedFormat() throws Exception {
        mvc.perform(get("/api/books").param("page", "abc"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.message", containsString("'page'")));
        mvc.perform(get("/api/books/abc")).andExpect(status().isBadRequest());
        mvc.perform(get("/api/books/-1")).andExpect(status().isBadRequest());
    }

    @Test
    void bookAsJsonOrHtmlByAcceptHeader() throws Exception {
        mvc.perform(get("/api/books/1").accept(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.book.title").value("Кобзар"));
        mvc.perform(get("/api/books/999").accept(MediaType.APPLICATION_JSON)).andExpect(status().isNotFound());
    }

    @Test
    void notFoundMethodNotAllowedAndMediaType() throws Exception {
        mvc.perform(get("/api/authors")).andExpect(status().isNotFound());
        mvc.perform(put("/api/books/1")).andExpect(status().isMethodNotAllowed()).andExpect(header().string("Allow", org.hamcrest.Matchers.allOf(
                org.hamcrest.Matchers.containsString("GET"), org.hamcrest.Matchers.containsString("DELETE"))));
        mvc.perform(post("/api/books/1/comments").contentType(MediaType.APPLICATION_FORM_URLENCODED).content("author=a"))
                .andExpect(status().isUnsupportedMediaType());
        mvc.perform(post("/api/books/1/comments").contentType(MediaType.APPLICATION_JSON).content("{broken"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void commentLifecycleAndBusinessRule() throws Exception {
        MvcResult created = mvc.perform(post("/api/books/2/comments").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"text\":\"Чудова п'єса\"}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.deletable").value(true))
                .andReturn();
        String location = created.getResponse().getHeader("Location");
        mvc.perform(delete(location)).andExpect(status().isNoContent());
        mvc.perform(delete(location)).andExpect(status().isNotFound());
        // лаб 9: seed-відгук Бібліотекаря 3-денної давності — автору 409 (вікно минуло), чужому читачу 403
        // лаб 10: CommentTooOldException → GlobalApiExceptionHandler → 400 {"error": "..."}
        // (правило 24 год перевіряється раніше за авторство, тож і чужому читачу — 400)
        mvc.perform(delete("/api/books/1/comments/1").with(user("Бібліотекар").roles("USER")))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").value("Коментар створено більше ніж 24 години тому і не може бути видалений"));
        mvc.perform(delete("/api/books/1/comments/1").with(user("reader").roles("USER"))).andExpect(status().isBadRequest());
    }

    /**
     * Лаб 8: видалення книги → 204, її відгуки зникають разом із нею (CascadeType.ALL).
     * @Transactional: запити MockMvc виконуються в транзакції тесту, яка відкочується, — інші тести бачать 18 книг.
     */
    @Test
    @org.springframework.transaction.annotation.Transactional
    void deleteBookCascadesToComments() throws Exception {
        mvc.perform(post("/api/books/16/comments").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"text\":\"Буде видалено разом із книгою\"}"))
                .andExpect(status().isCreated());
        mvc.perform(delete("/api/books/16")).andExpect(status().isNoContent());
        mvc.perform(get("/api/books/16").accept(MediaType.APPLICATION_JSON)).andExpect(status().isNotFound());
        mvc.perform(delete("/api/books/16")).andExpect(status().isNotFound());
    }
}
