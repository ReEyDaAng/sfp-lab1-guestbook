package ua.sumdu.bookcatalog.core.error;

/** Дія суперечить бізнес-правилу за поточного стану даних (у web-шарі → 409 Conflict). */
public class BusinessRuleViolationException extends DomainException {

    public BusinessRuleViolationException(String message) {
        super(message);
    }
}
