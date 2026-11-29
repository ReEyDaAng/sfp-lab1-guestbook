package ua.sumdu.bookcatalog.core.error;

/** Запитаний об'єкт не існує (у web-шарі → 404 Not Found). */
public class NotFoundException extends DomainException {

    public NotFoundException(String message) {
        super(message);
    }
}
