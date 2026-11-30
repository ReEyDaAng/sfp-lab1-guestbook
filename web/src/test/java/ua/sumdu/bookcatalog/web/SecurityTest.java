package ua.sumdu.bookcatalog.web;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.web.servlet.MockMvc;
import ua.sumdu.bookcatalog.core.service.CatalogService;

import java.util.Locale;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.endsWith;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestBuilders.formLogin;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestBuilders.logout;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.httpBasic;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.security.test.web.servlet.response.SecurityMockMvcResultMatchers.authenticated;
import static org.springframework.security.test.web.servlet.response.SecurityMockMvcResultMatchers.unauthenticated;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.forwardedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrlPattern;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.view;

/**
 * Лаб 9: автентифікація й авторизація. Облікові записи admin / reader — з міграції V4__seed_accounts.sql
 * (паролі Admin_2026 / Reader_2026 зберігаються як BCrypt-хеші).
 */
@SpringBootTest(properties = "spring.datasource.url=jdbc:h2:mem:security-test;DB_CLOSE_DELAY=-1")
@AutoConfigureMockMvc
@ExtendWith(OutputCaptureExtension.class)
class SecurityTest {

    private static final Locale UK = Locale.forLanguageTag("uk");

    @Autowired MockMvc mvc;
    @Autowired CatalogService catalog;
    @Autowired JdbcTemplate jdbc;

    // ---------- гості ----------

    @Test
    void guestIsRedirectedToLoginPage() throws Exception {
        mvc.perform(get("/books")).andExpect(status().isFound()).andExpect(redirectedUrlPattern("**/login"));
        mvc.perform(get("/login").locale(UK)).andExpect(status().isOk()).andExpect(view().name("auth/login"))
                .andExpect(content().string(containsString("name=\"_csrf\"")));
        mvc.perform(get("/register").locale(UK)).andExpect(status().isOk()).andExpect(view().name("auth/register"));
        mvc.perform(get("/css/style.css")).andExpect(status().isOk());
    }

    @Test
    void guestGets401FromApi() throws Exception {
        mvc.perform(get("/api/books"))
                .andExpect(status().isUnauthorized())
                .andExpect(header().string("WWW-Authenticate", containsString("Basic")))
                .andExpect(jsonPath("$.status").value(401))
                .andExpect(jsonPath("$.error").value("Unauthorized"));
        mvc.perform(get("/api/books").with(httpBasic("admin", "wrong"))).andExpect(status().isUnauthorized());
        mvc.perform(get("/actuator/health")).andExpect(jsonPath("$.status").exists());   // permitAll (UP або DOWN без SMTP)
    }

    // ---------- вхід і вихід ----------

    @Test
    void formLoginWithDatabaseUserAndLogout(CapturedOutput output) throws Exception {
        mvc.perform(formLogin("/login").user("admin").password("Admin_2026"))
                .andExpect(redirectedUrl("/books"))
                .andExpect(authenticated().withUsername("admin").withRoles("ADMIN"));
        mvc.perform(formLogin("/login").user("reader").password("wrong"))
                .andExpect(redirectedUrl("/login?error")).andExpect(unauthenticated());
        mvc.perform(formLogin("/login").user("Олена").password("anything"))   // автор без пароля
                .andExpect(redirectedUrl("/login?disabled"));
        mvc.perform(logout()).andExpect(redirectedUrl("/login?logout"));
        assertTrue(output.getOut().contains("LOGIN_SUCCESS user='admin'"), "audit of login");
        assertTrue(output.getOut().contains("LOGIN_FAILURE user='reader' reason=BadCredentialsException"));
    }

    @Test
    void apiWithBasicCredentials() throws Exception {
        mvc.perform(get("/api/books").with(httpBasic("reader", "Reader_2026"))).andExpect(status().isOk())
                .andExpect(jsonPath("$.totalItems").value(18));
        mvc.perform(delete("/api/books/5").with(httpBasic("reader", "Reader_2026")))
                .andExpect(status().isForbidden()).andExpect(jsonPath("$.status").value(403));
    }

    // ---------- ролі ----------

    @Test
    @WithMockUser(username = "reader", roles = "USER")
    void userCanReadButNotChangeCatalog(CapturedOutput output) throws Exception {
        mvc.perform(get("/books").locale(UK)).andExpect(status().isOk())
                .andExpect(content().string(org.hamcrest.Matchers.not(containsString("href=\"/books/add\""))));
        mvc.perform(get("/books/1").locale(UK)).andExpect(status().isOk())
                .andExpect(content().string(org.hamcrest.Matchers.not(containsString("/books/1/edit"))));
        mvc.perform(get("/books/add").locale(UK))
                .andExpect(status().isForbidden()).andExpect(forwardedUrl("/403"));
        mvc.perform(post("/books/add").with(csrf()).param("title", "T").param("author", "A").param("year", "2000"))
                .andExpect(status().isForbidden());
        mvc.perform(post("/books/1/delete").with(csrf())).andExpect(status().isForbidden());
        mvc.perform(get("/403").locale(UK)).andExpect(status().isForbidden())
                .andExpect(content().string(containsString("Доступ заборонено")));
        assertTrue(output.getOut().contains("ACCESS_DENIED user='reader' GET /books/add"));
    }

    @Test
    @WithMockUser(username = "admin", roles = "ADMIN")
    void adminSeesAndUsesAdminFunctions() throws Exception {
        mvc.perform(get("/books").locale(UK)).andExpect(content().string(containsString("href=\"/books/add\"")));
        mvc.perform(get("/books/2").locale(UK)).andExpect(content().string(containsString("/books/2/edit")));
        mvc.perform(get("/books/2/edit").locale(UK)).andExpect(status().isOk()).andExpect(view().name("book-form"));
        mvc.perform(post("/books/2/edit").with(csrf()).locale(UK)
                        .param("title", "Лісова пісня").param("author", "Леся Українка").param("year", "1911"))
                .andExpect(redirectedUrl("/books/2"));
        mvc.perform(post("/books/2/edit").locale(UK).param("title", "x").param("author", "y").param("year", "1"))
                .andExpect(status().isForbidden());   // без CSRF-токена
    }

    @Test
    @WithMockUser(username = "reader", roles = "USER")
    void methodSecurityGuardsCoreServiceToo() {
        // навіть в обхід URL-правил: @RolesAllowed("ADMIN") на CatalogService.addBook
        assertThrows(AccessDeniedException.class, () -> catalog.addBook("Обхід", "Хакер", 2020));
    }

    @Test
    @WithMockUser(username = "reader", roles = "USER")
    void userCannotDeleteForeignComment() throws Exception {
        // відгук 8 (V4) свіжий і належить reader → для Олени 403 (сторінка /403)
        mvc.perform(post("/books/1/comments/8/delete").with(csrf()).with(user("Олена").roles("USER")).locale(UK))
                .andExpect(status().isForbidden()).andExpect(view().name("error/403"));
    }

    // ---------- реєстрація ----------

    @Test
    void registrationWithEmailConfirmation() throws Exception {
        mvc.perform(post("/register").with(csrf()).locale(UK)
                        .param("username", "student").param("email", "student@example.com")
                        .param("password", "Student_2026").param("confirmPassword", "Student_2026"))
                .andExpect(redirectedUrl("/login?registered&mail=failed"));   // пошту в тесті не налаштовано
        String hash = jdbc.queryForObject("SELECT password FROM users WHERE username = 'student'", String.class);
        assertTrue(hash.startsWith("$2a$10$"), "password is stored as BCrypt hash");
        assertEquals("USER", jdbc.queryForObject("SELECT role FROM users WHERE username = 'student'", String.class));

        mvc.perform(formLogin("/login").user("student").password("Student_2026")).andExpect(redirectedUrl("/login?disabled"));
        String code = jdbc.queryForObject("SELECT confirmation_code FROM users WHERE username = 'student'", String.class);
        mvc.perform(get("/confirm").param("code", code)).andExpect(redirectedUrl("/login?confirmed"));
        mvc.perform(get("/confirm").param("code", code)).andExpect(redirectedUrl("/login?confirmError"));
        mvc.perform(formLogin("/login").user("student").password("Student_2026"))
                .andExpect(redirectedUrl("/books")).andExpect(authenticated().withRoles("USER"));
    }

    @Test
    void registrationValidation() throws Exception {
        mvc.perform(post("/register").with(csrf()).locale(UK)
                        .param("username", "admin").param("email", "x@example.com")
                        .param("password", "Password1").param("confirmPassword", "Password2"))
                .andExpect(view().name("auth/register"))
                .andExpect(content().string(containsString("Паролі не збігаються")));
        mvc.perform(post("/register").with(csrf()).locale(UK)
                        .param("username", "admin").param("email", "x@example.com")
                        .param("password", "Password1").param("confirmPassword", "Password1"))
                .andExpect(content().string(containsString("Це ім&#39;я вже зайняте")));
        mvc.perform(post("/register").with(csrf()).locale(UK)
                        .param("username", "a b").param("email", "bad").param("password", "1").param("confirmPassword", "1"))
                .andExpect(content().string(containsString("Некоректний e-mail")));
    }

    @Test
    @WithMockUser(username = "reader", roles = "USER")
    void loggedInUserSeesNameAndLogout() throws Exception {
        mvc.perform(get("/books").locale(UK))
                .andExpect(content().string(containsString("<span class=\"user-name\">reader</span>")))
                .andExpect(content().string(containsString("action=\"/logout\"")));
        mvc.perform(get("/login")).andExpect(redirectedUrl("/books"));
        mvc.perform(get("/nope").accept(MediaType.TEXT_HTML)).andExpect(status().isNotFound());
    }
}
