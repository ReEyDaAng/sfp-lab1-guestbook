package ua.sumdu.bookcatalog.persistence;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import ua.sumdu.bookcatalog.core.port.CatalogRepositoryPort;
import ua.sumdu.bookcatalog.core.port.CommentRepositoryPort;
import ua.sumdu.bookcatalog.core.port.RepositoryProvider;

/**
 * Реалізація RepositoryProvider для JDBC/H2. Зареєстрована у
 * META-INF/services/ua.sumdu.bookcatalog.core.port.RepositoryProvider, тому web-шар знаходить її
 * через ServiceLoader, не імпортуючи жодного класу з persistence.
 */
public class JdbcRepositoryProvider implements RepositoryProvider {

    public static final String URL_PROPERTY = "bookcatalog.db.url";
    public static final String DEFAULT_URL = "jdbc:h2:file:./data/catalog;AUTO_SERVER=TRUE";

    private static final Logger log = LoggerFactory.getLogger(JdbcRepositoryProvider.class);

    private final CatalogRepositoryPort catalog;
    private final CommentRepositoryPort comments;

    /** Конструктор для ServiceLoader: URL береться із системної властивості або за замовчуванням. */
    public JdbcRepositoryProvider() {
        this(System.getProperty(URL_PROPERTY, DEFAULT_URL));
    }

    public JdbcRepositoryProvider(String url) {
        JdbcConnectionFactory db = new JdbcConnectionFactory(url);
        new SchemaInitializer(db).initialize();
        this.catalog = new JdbcCatalogRepository(db);
        this.comments = new JdbcCommentRepository(db);
        log.info("JDBC repositories ready: {}", url);
    }

    @Override
    public CatalogRepositoryPort catalogRepository() {
        return catalog;
    }

    @Override
    public CommentRepositoryPort commentRepository() {
        return comments;
    }
}
