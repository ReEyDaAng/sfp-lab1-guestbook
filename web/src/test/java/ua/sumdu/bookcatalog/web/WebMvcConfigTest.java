package ua.sumdu.bookcatalog.web;

import org.junit.jupiter.api.Test;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.web.servlet.ServletRegistrationBean;
import org.springframework.context.ApplicationContext;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.web.servlet.DispatcherServlet;
import org.springframework.web.servlet.config.annotation.DelegatingWebMvcConfiguration;
import ua.sumdu.bookcatalog.web.config.WebConfig;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** Перевірка MVC-конфігурації: @EnableWebMvc, автоматична реєстрація DispatcherServlet, налаштування WebConfig. */
@SpringBootTest(properties = "spring.datasource.url=jdbc:h2:mem:mvc-test;DB_CLOSE_DELAY=-1")
@AutoConfigureMockMvc
@WithMockUser(roles = "USER")
class WebMvcConfigTest {

    @Autowired
    private ApplicationContext context;

    @Autowired
    private MockMvc mvc;

    @Test
    void enableWebMvcReplacesBootMvcAutoConfiguration() {
        assertTrue(WebConfig.class.isAnnotationPresent(org.springframework.web.servlet.config.annotation.EnableWebMvc.class));
        assertNotNull(context.getBean(DelegatingWebMvcConfiguration.class), "imported by @EnableWebMvc");
        assertFalse(context.containsBeanDefinition(
                "org.springframework.boot.autoconfigure.web.servlet.WebMvcAutoConfiguration"));
    }

    @Test
    void dispatcherServletIsRegisteredAutomatically() {
        assertNotNull(context.getBean(DispatcherServlet.class));
        var registration = (ServletRegistrationBean<?>) context.getBean("dispatcherServletRegistration");
        assertEquals(List.of("/"), List.copyOf(registration.getUrlMappings()));
    }

    @Test
    void webConfigProvidesStaticFilesForwardsAndJackson() throws Exception {
        mvc.perform(get("/")).andExpect(redirectedUrl("/books"));
        mvc.perform(get("/css/style.css")).andExpect(status().isOk());
        mvc.perform(get("/api/mvc"))
                .andExpect(jsonPath("$.enableWebMvc").value(true))
                .andExpect(jsonPath("$.dispatcherServlet.urlMappings[0]").value("/"))
                .andExpect(jsonPath("$.routes[?(@.path == '/api/comments' && @.methods == 'POST')]").exists());
    }
}
