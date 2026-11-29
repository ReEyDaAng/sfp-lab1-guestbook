package ua.sumdu.bookcatalog.core.error;

/** Некоректні вхідні дані (у web-шарі → 400 Bad Request). */
public class ValidationException extends DomainException {

    public ValidationException(String message) {
        super(message);
    }
}
