package ua.sumdu.bookcatalog.web;

import io.javalin.Javalin;
import io.javalin.testtools.JavalinTest;
import okhttp3.MediaType;
import okhttp3.RequestBody;
import okhttp3.Response;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Інтеграційні тести маршрутів Javalin: JavalinTest запускає застосунок на випадковому порту
 * і дає HTTP-клієнт. Кожен тест має власну in-memory базу H2 (через ServiceLoader, як у робочому режимі).
 */
class JavalinBookAppTest {

    private static final MediaType JSON = MediaType.get("application/json; charset=utf-8");

    private Javalin app;

    @BeforeEach
    void setUp() {
        System.setProperty("bookcatalog.db.url", "jdbc:h2:mem:" + UUID.randomUUID() + ";DB_CLOSE_DELAY=-1");
        app = JavalinBookApp.create(AppServices.create());
    }

    @Test
    void listBooksSupportsPagingAndSorting() {
        JavalinTest.test(app, (server, client) -> {
            Response r = client.get("/books?page=2&size=5&sort=year,desc");
            String body = r.body().string();
            assertEquals(200, r.code());
            assertEquals("application/json;charset=utf-8", r.header("Content-Type"));
            assertTrue(body.contains("\"page\":2") && body.contains("\"totalPages\":4"), body);
        });
    }

    @Test
    void invalidQueryParamGivesUnifiedError() {
        JavalinTest.test(app, (server, client) -> {
            Response r = client.get("/books?page=abc");
            String body = r.body().string();
            assertEquals(400, r.code());
            assertTrue(body.contains("\"status\":400") && body.contains("Parameter 'page'"), body);
        });
    }

    @Test
    void bookPageIsJsonForApiAndHtmlForBrowser() {
        JavalinTest.test(app, (server, client) -> {
            Response json = client.get("/books/1", b -> b.header("Accept", "application/json"));
            assertEquals(200, json.code());
            assertTrue(json.body().string().contains("Кобзар"));
            assertEquals("Accept", json.header("Vary"));

            Response html = client.get("/books/1", b -> b.header("Accept", "text/html"));
            assertTrue(html.header("Content-Type").startsWith("text/html"));
            assertTrue(html.body().string().startsWith("<!DOCTYPE html>"));
        });
    }

    @Test
    void notFoundAndMethodNotAllowed() {
        JavalinTest.test(app, (server, client) -> {
            assertEquals(404, client.get("/books/999").code());
            assertEquals(404, client.get("/no-such-endpoint").code());
            Response put = client.put("/books/1");
            assertEquals(405, put.code());
            assertEquals("GET", put.header("Allow"));
        });
    }

    @Test
    void commentLifecycle() {
        JavalinTest.test(app, (server, client) -> {
            Response created = client.request("/books/2/comments", b -> b.post(
                    RequestBody.create("{\"author\":\"Олена\",\"text\":\"Чудова п'єса\"}", JSON)));
            assertEquals(201, created.code());
            String location = created.header("Location");
            assertNotNull(location);

            assertEquals(204, client.delete(location).code());
            assertEquals(404, client.delete(location).code());
        });
    }

    @Test
    void businessRuleAndRequestErrors() {
        JavalinTest.test(app, (server, client) -> {
            assertEquals(409, client.delete("/books/1/comments/1").code(), "seed comment is 3 days old");
            Response notJson = client.request("/books/1/comments", b -> b.post(
                    RequestBody.create("author=a&text=b", MediaType.get("application/x-www-form-urlencoded"))));
            assertEquals(415, notJson.code());
            Response broken = client.request("/books/1/comments", b -> b.post(RequestBody.create("{broken", JSON)));
            assertEquals(400, broken.code());
        });
    }
}
