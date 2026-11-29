package ua.sumdu.bookcatalog.core.port;

/**
 * Точка розширення для підключення реалізації портів без залежності на неї під час компіляції.
 * Реалізація реєструється у META-INF/services і знаходиться через java.util.ServiceLoader.
 */
public interface RepositoryProvider {

    CatalogRepositoryPort catalogRepository();

    CommentRepositoryPort commentRepository();
}
