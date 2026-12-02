package ua.sumdu.bookcatalog.web;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

import static org.hamcrest.Matchers.containsString;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestBuilders.formLogin;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.httpBasic;
import static org.springframework.security.test.web.servlet.response.SecurityMockMvcResultMatchers.authenticated;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Комплексна лаба: продакшн-профіль. БД тут — H2 у пам'яті (PostgreSQL перевіряє CI-задача postgres-smoke),
 * решта налаштувань — з application-prod.yaml: Actuator, адміністратор зі змінних середовища.
 */
@SpringBootTest(properties = {
        "spring.datasource.url=jdbc:h2:mem:prod-test;DB_CLOSE_DELAY=-1",
        "spring.datasource.username=sa",
        "spring.datasource.password=",
        "catalog.admin.username=root",
        "catalog.admin.email=root@example.com",
        "catalog.admin.password=Root_Pass_2026"
})
@ActiveProfiles("prod")
@AutoConfigureMockMvc
class ProdProfileTest {

    @Autowired
    private MockMvc mvc;

    @Test
    void healthIsPublicButDetailsOnlyForAdmin() throws Exception {
        mvc.perform(get("/actuator/health"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("UP"))
                .andExpect(jsonPath("$.components").doesNotExist());
        mvc.perform(get("/actuator/health").with(httpBasic("root", "Root_Pass_2026")))
                .andExpect(jsonPath("$.components.db.status").value("UP"))
                .andExpect(jsonPath("$.components.mail").doesNotExist());
    }

    @Test
    void onlyHealthAndInfoAreExposed() throws Exception {
        mvc.perform(get("/actuator/info").with(httpBasic("root", "Root_Pass_2026")))
                .andExpect(jsonPath("$.app.name").value("Book Catalog"));
        mvc.perform(get("/actuator/beans").with(httpBasic("root", "Root_Pass_2026"))).andExpect(status().isNotFound());
        mvc.perform(post("/actuator/shutdown").with(httpBasic("root", "Root_Pass_2026"))).andExpect(status().isNotFound());
    }

    @Test
    void adminFromEnvironmentCanLogIn() throws Exception {
        mvc.perform(formLogin("/login").user("root").password("Root_Pass_2026"))
                .andExpect(authenticated().withUsername("root").withRoles("ADMIN"));
    }

    @Test
    void registrationWorksWithoutSmtp() throws Exception {
        mvc.perform(post("/register").with(org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf())
                        .param("username", "cloud_user").param("email", "cloud@example.com")
                        .param("password", "Cloud_2026").param("confirmPassword", "Cloud_2026"))
                .andExpect(status().is3xxRedirection())
                .andExpect(org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl("/login?registered"));
        mvc.perform(formLogin("/login").user("cloud_user").password("Cloud_2026"))
                .andExpect(authenticated().withRoles("USER"));
        mvc.perform(get("/h2-console")).andExpect(status().is3xxRedirection());   // консоль вимкнено → лише логін
        mvc.perform(get("/login")).andExpect(content().string(containsString("name=\"_csrf\"")));
    }
}
