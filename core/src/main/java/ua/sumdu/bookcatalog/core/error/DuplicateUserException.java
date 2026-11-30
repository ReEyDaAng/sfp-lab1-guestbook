package ua.sumdu.bookcatalog.core.error;

/** Лаб 9: ім'я користувача або e-mail уже зайняті (409); field — яке саме поле форми підсвітити. */
public class DuplicateUserException extends BusinessRuleViolationException {

    private final String field;

    public DuplicateUserException(String field, String message) {
        super(message);
        this.field = field;
    }

    public String field() {
        return field;
    }
}
