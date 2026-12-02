package ua.sumdu.bookcatalog.web.config;

import org.apache.commons.logging.Log;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.env.EnvironmentPostProcessor;
import org.springframework.boot.logging.DeferredLogFactory;
import org.springframework.core.Ordered;
import org.springframework.core.env.ConfigurableEnvironment;
import org.springframework.core.env.MapPropertySource;

import java.net.URI;
import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.Map;

/**
 * Комплексна лаба: Render (і Heroku-подібні платформи) видають рядок підключення у форматі
 * {@code postgresql://user:password@host:port/database}, а JDBC-драйверу потрібен
 * {@code jdbc:postgresql://host:port/database}. Якщо spring.datasource.url (змінна SPRING_DATASOURCE_URL)
 * задано у форматі платформи, процесор перетворює його на JDBC-URL і бере логін і пароль із URL.
 * Так у Render можна вставити Internal Database URL як є.
 * <p>
 * Реєструється в META-INF/spring.factories і виконується після читання application*.yaml.
 */
public class DatabaseUrlEnvironmentPostProcessor implements EnvironmentPostProcessor, Ordered {

    static final String SOURCE = "platformDatabaseUrl";

    private final Log log;

    public DatabaseUrlEnvironmentPostProcessor(DeferredLogFactory logFactory) {
        this.log = logFactory.getLog(DatabaseUrlEnvironmentPostProcessor.class);
    }

    @Override
    public void postProcessEnvironment(ConfigurableEnvironment env, SpringApplication application) {
        String url = env.getProperty("spring.datasource.url");
        Map<String, Object> converted = convert(url);
        if (converted.isEmpty()) {
            return;
        }
        env.getPropertySources().addFirst(new MapPropertySource(SOURCE, converted));
        log.info("spring.datasource.url converted from platform format to " + converted.get("spring.datasource.url"));
    }

    /** postgres[ql]://user:pass@host[:port]/db[?query] → spring.datasource.url / username / password. */
    static Map<String, Object> convert(String url) {
        Map<String, Object> props = new HashMap<>();
        if (url == null || !(url.startsWith("postgres://") || url.startsWith("postgresql://"))) {
            return props;
        }
        URI uri = URI.create(url);
        StringBuilder jdbc = new StringBuilder("jdbc:postgresql://").append(uri.getHost());
        if (uri.getPort() > 0) {
            jdbc.append(':').append(uri.getPort());
        }
        jdbc.append(uri.getRawPath() == null || uri.getRawPath().isEmpty() ? "/" : uri.getRawPath());
        if (uri.getRawQuery() != null) {
            jdbc.append('?').append(uri.getRawQuery());
        }
        props.put("spring.datasource.url", jdbc.toString());
        String userInfo = uri.getRawUserInfo();
        if (userInfo != null) {
            int colon = userInfo.indexOf(':');
            props.put("spring.datasource.username", decode(colon < 0 ? userInfo : userInfo.substring(0, colon)));
            if (colon >= 0) {
                props.put("spring.datasource.password", decode(userInfo.substring(colon + 1)));
            }
        }
        return props;
    }

    private static String decode(String s) {
        return URLDecoder.decode(s, StandardCharsets.UTF_8);
    }

    @Override
    public int getOrder() {
        return Ordered.LOWEST_PRECEDENCE;   // після ConfigDataEnvironmentPostProcessor (application*.yaml)
    }
}
