package ua.sumdu.bookcatalog.core.error;

/**
 * Збій сховища даних. Частина контракту портів: адаптер (persistence) загортає в нього
 * свої технічні винятки (SQLException тощо), щоб шари вище не знали про JDBC (у web-шарі → 500).
 */
public class RepositoryException extends DomainException {

    public RepositoryException(String message, Throwable cause) {
        super(message, cause);
    }
}
