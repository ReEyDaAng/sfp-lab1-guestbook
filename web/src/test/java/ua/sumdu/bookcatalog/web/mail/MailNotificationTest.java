package ua.sumdu.bookcatalog.web.mail;

import com.icegreen.greenmail.configuration.GreenMailConfiguration;
import com.icegreen.greenmail.junit5.GreenMailExtension;
import com.icegreen.greenmail.util.GreenMailUtil;
import com.icegreen.greenmail.util.ServerSetupTest;
import jakarta.mail.internet.MimeMessage;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.security.test.context.support.WithMockUser;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import org.junit.jupiter.api.extension.RegisterExtension;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.web.servlet.MockMvc;

import java.util.Locale;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.flash;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Наскрізна перевірка: POST /books/add → CatalogService зберігає книгу → MailService рендерить new_book.ftl
 * → JavaMailSender надсилає лист на SMTP-сервер GreenMail (localhost:3025).
 */
@SpringBootTest(properties = {
        "spring.datasource.url=jdbc:h2:mem:mail-test;DB_CLOSE_DELAY=-1",
        "spring.mail.host=localhost",
        "spring.mail.port=3025",
        "spring.mail.username=bookapp@localhost",
        "spring.mail.password=secret",
        "spring.mail.properties.mail.smtp.starttls.enable=false",
        "catalog.mail.to=reader@localhost",
        "catalog.mail.from=bookapp@localhost",
        "catalog.mail.logo-url=https://example.org/logo.png"
})
@AutoConfigureMockMvc
@WithMockUser(username = "admin", roles = "ADMIN")   // лаб 9: додавати книги може лише ADMIN
class MailNotificationTest {

    @RegisterExtension
    static GreenMailExtension greenMail = new GreenMailExtension(ServerSetupTest.SMTP)
            .withConfiguration(GreenMailConfiguration.aConfig().withUser("bookapp@localhost", "secret"));

    @Autowired
    private MockMvc mvc;

    @BeforeEach
    void clean() throws Exception {
        greenMail.purgeEmailFromAllMailboxes();
    }

    @Test
    void addingRareBookSendsHtmlEmail() throws Exception {
        mvc.perform(post("/books/add").with(csrf()).locale(Locale.forLanguageTag("uk"))
                        .param("title", "Енеїда").param("author", "Іван Котляревський").param("year", "1798"))
                .andExpect(status().is3xxRedirection())
                .andExpect(flash().attribute("flash", org.hamcrest.Matchers.hasToString(
                        org.hamcrest.Matchers.containsString("mailSent"))));

        MimeMessage[] received = greenMail.getReceivedMessages();
        assertEquals(1, received.length);
        MimeMessage m = received[0];
        assertEquals(MailService.SUBJECT, m.getSubject());
        assertEquals("reader@localhost", m.getAllRecipients()[0].toString());
        assertEquals("bookapp@localhost", m.getFrom()[0].toString());

        String body = GreenMailUtil.getBody(m);
        assertTrue(body.contains("text/html"), "HTML part");
        String html = new String(m.getRawInputStream().readAllBytes(), "UTF-8");
        assertTrue(GreenMailUtil.getWholeMessage(m).contains("multipart/mixed"), "MULTIPART_MODE_MIXED_RELATED");
        String decoded = MailTestSupport.html(m);
        assertTrue(decoded.contains("Енеїда") && decoded.contains("Іван Котляревський") && decoded.contains("1798"));
        assertTrue(decoded.contains("Раритетне видання!"));
        assertTrue(decoded.matches("(?s).*Додано: \\d{4}-\\d{2}-\\d{2} \\d{2}:\\d{2}.*"), "yyyy-MM-dd HH:mm");
        assertTrue(decoded.contains("https://example.org/logo.png"));
        assertFalse(html.isEmpty());
    }

    @Test
    void modernBookEmailHasNoRareBlock() throws Exception {
        mvc.perform(post("/books/add").with(csrf()).param("title", "Нова книга").param("author", "Автор").param("year", "2015"))
                .andExpect(status().is3xxRedirection());
        String decoded = MailTestSupport.html(greenMail.getReceivedMessages()[0]);
        assertTrue(decoded.contains("Нова книга"));
        assertFalse(decoded.contains("Раритетне видання"));
    }
}
