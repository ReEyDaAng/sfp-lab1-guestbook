package ua.sumdu.bookcatalog.web;

import org.junit.jupiter.api.Test;
import org.springframework.security.test.context.support.WithMockUser;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.web.servlet.MockMvc;

import java.util.Locale;

import static org.hamcrest.Matchers.allOf;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.matchesPattern;
import static org.hamcrest.Matchers.not;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.flash;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.model;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrlPattern;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.view;

/** Серверний рендеринг Thymeleaf: контролер → Model → шаблон; форми; умовні елементи; i18n. */
@SpringBootTest(properties = "spring.datasource.url=jdbc:h2:mem:pages-test;DB_CLOSE_DELAY=-1")
@AutoConfigureMockMvc
@WithMockUser(username = "admin", roles = "ADMIN")   // лаб 9: сторінки — лише для автентифікованих
class ThymeleafPagesTest {

    private static final Locale UK = Locale.forLanguageTag("uk");

    @Autowired
    private MockMvc mvc;

    @Test
    void booksPageRendersCollectionFromModel() throws Exception {
        mvc.perform(get("/books").param("sort", "year,desc").locale(UK))
                .andExpect(status().isOk())
                .andExpect(view().name("books"))
                .andExpect(model().attribute("books", hasSize(10)))
                .andExpect(content().string(allOf(
                        containsString("<h1>Список книг</h1>"),
                        containsString("Effective Java"),
                        containsString("class=\"topbar\""))));      // фрагмент header підключено
    }

    @Test
    void emptyCollectionShowsNoBooksMessage() throws Exception {
        mvc.perform(get("/books").param("q", "немає-такої-книги").locale(UK))
                .andExpect(model().attribute("books", hasSize(0)))
                .andExpect(content().string(allOf(containsString("Немає книг"), not(containsString("<table")))));
    }

    @Test
    void interfaceIsLocalizedByAcceptLanguage() throws Exception {
        mvc.perform(get("/books").header("Accept-Language", "en-US,en;q=0.9"))
                .andExpect(content().string(allOf(containsString("<h1>Books</h1>"), containsString("Add a book"))));
        mvc.perform(get("/books").header("Accept-Language", "uk-UA,uk;q=0.9"))
                .andExpect(content().string(containsString("<h1>Список книг</h1>")));
        mvc.perform(get("/books").header("Accept-Language", "de-DE")) // непідтримувана мова → українська
                .andExpect(content().string(containsString("<h1>Список книг</h1>")));
    }

    @Test
    void addFormBindsFieldsToBookObject() throws Exception {
        mvc.perform(get("/books/add").locale(UK))
                .andExpect(view().name("book-form"))
                .andExpect(model().attributeExists("book"))
                .andExpect(content().string(allOf(
                        containsString("id=\"title\" name=\"title\""),
                        containsString("id=\"year\" name=\"year\""))));
    }

    @Test
    void validFormRedirectsToNewBookWithFlash() throws Exception {
        String url = mvc.perform(post("/books/add").with(csrf()).locale(UK)
                        .param("title", "Енеїда").param("author", "Іван Котляревський").param("year", "1798"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrlPattern("/books/*"))
                .andExpect(flash().attributeExists("flash"))
                .andReturn().getResponse().getRedirectedUrl();
        mvc.perform(get(url).locale(UK)).andExpect(content().string(containsString("Енеїда")));
    }

    @Test
    void invalidFormIsShownAgainWithLocalizedErrors() throws Exception {
        mvc.perform(post("/books/add").with(csrf()).locale(UK).param("title", " ").param("author", "Автор").param("year", "abc"))
                .andExpect(status().isOk())
                .andExpect(view().name("book-form"))
                .andExpect(model().attributeHasFieldErrors("book", "title", "year"))
                .andExpect(content().string(allOf(
                        containsString("Вкажіть назву книги"),
                        containsString("Рік має бути цілим числом"),
                        containsString("value=\"Автор\""))));          // введене значення збережено
        mvc.perform(post("/books/add").with(csrf()).locale(Locale.ENGLISH).param("title", "").param("author", "A").param("year", "1"))
                .andExpect(content().string(containsString("Please enter the title")));
    }

    @Test
    void futureYearRejectedByCoreRule() throws Exception {
        mvc.perform(post("/books/add").with(csrf()).locale(UK).param("title", "T").param("author", "A").param("year", "3000"))
                .andExpect(view().name("book-form"))
                .andExpect(content().string(containsString("Каталог відхилив дані")));
    }

    @Test
    void bookPageAndErrorPage() throws Exception {
        mvc.perform(get("/books/1").locale(UK).with(user("reader").roles("USER")))
                .andExpect(view().name("book"))
                .andExpect(content().string(allOf(containsString("Кобзар"), containsString("видалення вже недоступне"))));
        mvc.perform(get("/books/999").locale(UK))
                .andExpect(status().isNotFound())
                .andExpect(view().name("error/404"))
                .andExpect(content().string(containsString("Сторінку не знайдено")));
    }

    @Test
    void commentFormOnBookPage() throws Exception {
        mvc.perform(post("/books/2/comments").with(csrf()).with(user("Олена").roles("USER")).locale(UK).param("text", "Чудово"))
                .andExpect(redirectedUrl("/books/2"));
        mvc.perform(post("/books/2/comments").with(csrf()).with(user("Олена").roles("USER")).locale(UK).param("text", ""))
                .andExpect(view().name("book"))
                .andExpect(content().string(containsString("Напишіть текст відгуку")));
        // власний відгук, старший за 24 години → бізнес-правило (flash), а не 403
        mvc.perform(post("/books/1/comments/1/delete").with(csrf()).with(user("Бібліотекар").roles("USER")).locale(UK))
                // лаб 10: CommentTooOldException → UiExceptionHandler → redirect:/oops з повідомленням
                .andExpect(redirectedUrl("/oops"))
                .andExpect(flash().attribute("errorMessage", "Коментар створено більше ніж 24 години тому і не може бути видалений"));
        mvc.perform(get("/oops").locale(UK).flashAttr("errorMessage", "Повідомлення").flashAttr("backUrl", "/books/1"))
                .andExpect(view().name("error/message"))
                .andExpect(content().string(allOf(containsString("Дію не виконано"), containsString("Повідомлення"))));
    }

    @Test
    void bannedWordsAreShownAsFieldError() throws Exception {
        mvc.perform(post("/books/2/comments").with(csrf()).with(user("Олена").roles("USER")).locale(UK)
                        .param("text", "Купуйте рекламу в нашому КАЗИНО"))
                .andExpect(view().name("book"))
                .andExpect(model().attributeHasFieldErrors("commentForm", "text"))
                .andExpect(content().string(containsString("Відгук містить заборонені слова: казино")));
    }

    // ---------- Лаб 8: сторінка відгуків користувача ----------

    @Test
    void userCommentsPageListsCommentsWithBooks() throws Exception {
        // id=3 — «Андрій» з V2__seed_data.sql: два відгуки, новіші зверху
        mvc.perform(get("/users/3/comments").locale(UK))
                .andExpect(status().isOk())
                .andExpect(view().name("user-comments"))
                .andExpect(model().attribute("username", "Андрій"))
                .andExpect(model().attribute("comments", hasSize(2)))
                .andExpect(content().string(allOf(
                        containsString("Відгуки користувача Андрій"),
                        matchesPattern("(?s).*Clean Code.*Refactoring.*"),     // новіший відгук — першим
                        containsString("href=\"/books/12\""))));
    }

    @Test
    void commentAuthorLinksToUserPageAndNewAuthorBecomesUser() throws Exception {
        mvc.perform(get("/books/1").locale(UK))
                .andExpect(content().string(containsString("href=\"/users/1/comments\"")));
        mvc.perform(post("/books/3/comments").with(csrf()).with(user("Новий читач").roles("USER")).locale(UK).param("text", "Атмосферна повість"))
                .andExpect(status().is3xxRedirection());
        mvc.perform(get("/books/3").locale(UK))
                .andExpect(content().string(matchesPattern("(?s).*href=\"/users/\\d+/comments\"[^>]*>Новий читач<.*")));
    }

    @Test
    void unknownUserGives404Page() throws Exception {
        mvc.perform(get("/users/999/comments").locale(UK))
                .andExpect(status().isNotFound())
                .andExpect(view().name("error/404"));
    }
}
