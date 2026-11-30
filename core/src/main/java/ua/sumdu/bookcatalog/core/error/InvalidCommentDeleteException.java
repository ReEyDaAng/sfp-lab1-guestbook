package ua.sumdu.bookcatalog.core.error;

/**
 * Лаб 10: некоректні дані запиту на видалення відгуку — неправильні ідентифікатори,
 * відсутній або підроблений createdAt. Підклас ValidationException: у web-шарі → 400 Bad Request.
 */
public class InvalidCommentDeleteException extends ValidationException {

    public InvalidCommentDeleteException(String message) {
        super(message);
    }
}
