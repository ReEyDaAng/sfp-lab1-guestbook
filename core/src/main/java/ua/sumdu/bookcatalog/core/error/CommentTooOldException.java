package ua.sumdu.bookcatalog.core.error;

/**
 * Лаб 10: відгук старший за вікно видалення/редагування (24 год за замовчуванням).
 * Порушення бізнес-правила; GlobalApiExceptionHandler відповідає на нього 400 Bad Request.
 */
public class CommentTooOldException extends BusinessRuleViolationException {

    public CommentTooOldException(String message) {
        super(message);
    }
}
