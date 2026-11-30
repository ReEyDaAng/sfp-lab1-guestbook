package ua.sumdu.bookcatalog.web.mail;

import org.junit.jupiter.api.Test;
import org.springframework.security.test.context.support.WithMockUser;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.web.servlet.MockMvc;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.hasToString;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.flash;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** SMTP-сервер недоступний: книга все одно зберігається, користувач бачить попередження. */
@SpringBootTest(properties = {
        "spring.datasource.url=jdbc:h2:mem:mail-failure-test;DB_CLOSE_DELAY=-1",
        "spring.mail.host=localhost",
        "spring.mail.port=3999",
        "spring.mail.properties.mail.smtp.auth=false",
        "spring.mail.properties.mail.smtp.starttls.enable=false",
        "catalog.mail.to=reader@localhost",
        "catalog.mail.from=bookapp@localhost"
})
@AutoConfigureMockMvc
@WithMockUser(username = "admin", roles = "ADMIN")   // лаб 9: додавати книги може лише ADMIN
class MailFailureTest {

    @Autowired
    private MockMvc mvc;

    @Test
    void bookIsSavedEvenIfMailFails() throws Exception {
        String url = mvc.perform(post("/books/add").with(csrf()).param("title", "Без листа").param("author", "Автор").param("year", "2001"))
                .andExpect(status().is3xxRedirection())
                .andExpect(flash().attribute("flash", hasToString(containsString("mailFailed"))))
                .andReturn().getResponse().getRedirectedUrl();
        mvc.perform(get(url)).andExpect(content().string(containsString("Без листа")));
    }
}
