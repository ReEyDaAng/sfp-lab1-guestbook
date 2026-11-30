package ua.sumdu.bookcatalog.web;

import org.junit.jupiter.api.Test;
import org.springframework.security.test.context.support.WithMockUser;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import static org.hamcrest.Matchers.matchesPattern;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** CRUD відгуків через /api/comments: контролер → CommentService (core) → JpaCommentRepository (persistence). */
@SpringBootTest(properties = "spring.datasource.url=jdbc:h2:mem:comments-test;DB_CLOSE_DELAY=-1")
@AutoConfigureMockMvc
@WithMockUser(username = "Олена", roles = "USER")   // лаб 9: автор відгуку — автентифікований користувач
class CommentsApiTest {

    @Autowired
    private MockMvc mvc;

    @Test
    void fullCrudCycle() throws Exception {
        String location = mvc.perform(post("/api/comments").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"bookId\":3,\"text\":\"Перша версія\"}"))
                .andExpect(status().isCreated())
                .andExpect(header().string("Location", matchesPattern("/api/comments/\\d+")))
                .andExpect(jsonPath("$.bookId").value(3))
                .andExpect(jsonPath("$.author").value("Олена"))
                .andExpect(jsonPath("$.createdAt", matchesPattern("\\d{4}-\\d{2}-\\d{2}T.*Z"))) // ISO, не число
                .andReturn().getResponse().getHeader("Location");

        mvc.perform(get(location)).andExpect(status().isOk()).andExpect(jsonPath("$.text").value("Перша версія"));
        mvc.perform(get("/api/comments").param("bookId", "3")).andExpect(jsonPath("$.length()").value(1));
        mvc.perform(get("/api/books/3").accept(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.comments[0].text").value("Перша версія"));

        mvc.perform(put(location).contentType(MediaType.APPLICATION_JSON).content("{\"text\":\"Друга версія\"}"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.text").value("Друга версія"));

        mvc.perform(delete(location)).andExpect(status().isNoContent());
        mvc.perform(get(location)).andExpect(status().isNotFound());
    }

    @Test
    void businessRulesFromCore() throws Exception {
        mvc.perform(post("/api/comments").contentType(MediaType.APPLICATION_JSON).content("{\"author\":\"a\",\"text\":\"b\"}"))
                .andExpect(status().isBadRequest()).andExpect(jsonPath("$.message").value("Field 'bookId' is required"));
        mvc.perform(post("/api/comments").contentType(MediaType.APPLICATION_JSON).content("{\"bookId\":1,\"text\":\" \"}"))
                .andExpect(status().isBadRequest()).andExpect(jsonPath("$.message").value("Field 'text' is required"));
        mvc.perform(post("/api/comments").contentType(MediaType.APPLICATION_JSON).content("{\"bookId\":-1,\"author\":\"a\",\"text\":\"b\"}"))
                .andExpect(status().isBadRequest());
        mvc.perform(post("/api/comments").contentType(MediaType.APPLICATION_JSON).content("{\"bookId\":999,\"author\":\"a\",\"text\":\"b\"}"))
                .andExpect(status().isNotFound());
        mvc.perform(put("/api/comments/1").contentType(MediaType.APPLICATION_JSON).content("{\"text\":\"x\"}")
                        .with(user("Бібліотекар").roles("USER")))
                .andExpect(status().isBadRequest())   // лаб 10: власний seed-відгук, старший за 24 години
                .andExpect(jsonPath("$.error").value("Коментар створено більше ніж 24 години тому і не може бути змінений"));
        mvc.perform(put("/api/comments/1").contentType(MediaType.APPLICATION_JSON).content("{\"text\":\"x\"}"))
                .andExpect(status().isForbidden()); // лаб 9: чужий відгук
        mvc.perform(get("/api/comments")).andExpect(status().isBadRequest()); // немає bookId
    }
}
