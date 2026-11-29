package ua.sumdu.bookcatalog.web;

import com.fasterxml.jackson.core.JacksonException;
import io.javalin.Javalin;
import io.javalin.http.Context;
import io.javalin.http.HttpResponseException;
import io.javalin.http.staticfiles.Location;
import io.javalin.json.JavalinJackson;
import io.javalin.validation.ValidationException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.stream.Collectors;

/**
 * Точка входу Javalin-версії (лаб 3): вбудований Jetty, маршрути, middleware і обробка винятків.
 * Запуск: {@code mvn -pl web -am compile exec:java}, далі http://localhost:7070/
 */
public final class JavalinBookApp {

    public static final int DEFAULT_PORT = 7070;

    private static final Logger log = LoggerFactory.getLogger(JavalinBookApp.class);
    private static final String START_NANOS = "startNanos";

    private JavalinBookApp() {
    }

    public static void main(String[] args) {
        int port = args.length > 0 ? Integer.parseInt(args[0]) : DEFAULT_PORT;
        create(AppServices.create()).start(port);
        log.info("Javalin Book Catalog started on http://localhost:{}/", port);
    }

    /** Створює налаштований, але ще не запущений застосунок (тести запускають його на випадковому порту). */
    public static Javalin create(AppServices services) {
        BookRoutes routes = new BookRoutes(services.catalog(), services.comments());

        Javalin app = Javalin.create(config -> {
            config.showJavalinBanner = false;
            config.jsonMapper(new JavalinJackson(JsonResponses.MAPPER, false)); // той самий Jackson, що й у сервлетах
            config.http.prefer405over404 = true;            // відомий шлях + чужий метод → 405, а не 404
            config.staticFiles.add("/public", Location.CLASSPATH); // index.html, book.html, style.css
        });

        // ---------- middleware ----------
        app.before(ctx -> {
            ctx.attribute(START_NANOS, System.nanoTime());
            log.info("--> {}", target(ctx));
        });
        app.after(ctx -> {
            Long start = ctx.attribute(START_NANOS);
            long ms = start == null ? 0 : (System.nanoTime() - start) / 1_000_000;
            log.info("<-- {} {} ({} ms)", ctx.statusCode(), target(ctx), ms);
        });

        // ---------- маршрути ----------
        app.get("/books", routes::listBooks);
        app.get("/books/{id}", routes::showBook);
        app.post("/books/{id}/comments", routes::addComment);
        app.delete("/books/{id}/comments/{commentId}", routes::deleteComment);

        // ---------- централізована обробка винятків ----------
        // Javalin обирає обробник за найближчим типом винятку в ієрархії класів
        app.exception(ValidationException.class, (e, ctx) -> error(ctx, 400, describe(e), e));
        app.exception(JacksonException.class, (e, ctx) -> error(ctx, 400, "Malformed JSON body", e));
        app.exception(HttpResponseException.class, (e, ctx) -> {   // 404 «Endpoint not found», 405 тощо
            String message = e.getMessage();
            String allowed = e.getDetails().getOrDefault("availableMethods", e.getDetails().get("Available methods"));
            if (e.getStatus() == 405 && allowed != null) {
                ctx.header("Allow", allowed);
                message = "Method " + ctx.method() + " is not supported here, use " + allowed;
            }
            error(ctx, e.getStatus(), message, e);
        });
        app.exception(Exception.class, (e, ctx) -> {
            ApiErrors.Resolved r = ApiErrors.resolve(e); // доменні винятки → 400/404/409, решта → 500
            error(ctx, r.status(), r.message(), e);
        });
        return app;
    }

    private static void error(Context ctx, int status, String message, Exception e) {
        ApiError body = ApiErrors.report(target(ctx), ctx.path(), status, message, e);
        BookRoutes.json(ctx, status, body);
    }

    /** Помилки валідатора Javalin: {"page": [TYPE_CONVERSION_FAILED]} → зрозумілий текст. */
    private static String describe(ValidationException e) {
        return e.getErrors().entrySet().stream()
                .map(en -> "Parameter '" + en.getKey() + "' is invalid: " + en.getValue().stream()
                        .map(err -> err.getMessage() + " (value '" + err.getValue() + "')")
                        .collect(Collectors.joining(", ")))
                .collect(Collectors.joining("; "));
    }

    private static String target(Context ctx) {
        String query = ctx.queryString();
        return ctx.method() + " " + ctx.path() + (query == null ? "" : "?" + query);
    }
}
