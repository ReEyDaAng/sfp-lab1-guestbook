package ua.sumdu.bookcatalog.core.error;

/** Некоректні вхідні дані (у web-шарі → 400 Bad Request). */
public class ValidationException extends DomainException {

    public ValidationException(String message) {
        super(message);
    }

    /** Бізнес-правило для ідентифікаторів: лише додатні числа (лаб 5: перевірка перенесена з контролерів у core). */
    public static long requirePositiveId(long id, String name) {
        if (id <= 0) throw new ValidationException(name + " must be a positive integer, got '" + id + "'");
        return id;
    }
}
