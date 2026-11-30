package ua.sumdu.bookcatalog.core.error;

/** Лаб 9: користувач автентифікований, але не має права на дію (у web-шарі → 403 Forbidden). */
public class ForbiddenException extends DomainException {

    public ForbiddenException(String message) {
        super(message);
    }
}
