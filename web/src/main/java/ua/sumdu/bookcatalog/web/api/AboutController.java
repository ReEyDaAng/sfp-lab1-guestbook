package ua.sumdu.bookcatalog.web.api;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.env.Environment;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;
import ua.sumdu.bookcatalog.web.config.CatalogProperties;
import ua.sumdu.bookcatalog.web.support.BeanInventory;

import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * GET /api/about — діагностичний ендпоїнт: налаштування застосунку і власні біни контейнера.
 * Навмисно використовує ін'єкцію через поля (@Autowired, @Value) — для порівняння з конструкторною
 * ін'єкцією в BooksController.
 */
@RestController
public class AboutController {

    @Value("${spring.application.name}")
    private String appName;

    @Autowired
    private CatalogProperties props;

    @Autowired
    private BeanInventory inventory;

    @Autowired
    private Environment env;

    @GetMapping("/api/about")
    public Map<String, Object> about() {
        Map<String, Object> out = new LinkedHashMap<>();
        out.put("application", appName);
        out.put("serverPort", env.getProperty("local.server.port"));
        out.put("activeProfiles", Arrays.asList(env.getActiveProfiles()));
        out.put("catalog", props);
        out.put("applicationBeans", inventory.applicationBeans());
        return out;
    }
}
