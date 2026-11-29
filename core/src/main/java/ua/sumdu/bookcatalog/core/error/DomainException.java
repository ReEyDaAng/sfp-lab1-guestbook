package ua.sumdu.bookcatalog.core.error;

/**
 * Базовий виняток доменного шару. Конкретні підкласи описують категорію проблеми
 * (валідація, не знайдено, порушення бізнес-правила, збій сховища), а як саме її показати
 * користувачу (наприклад, яким HTTP-кодом) вирішує зовнішній шар.
 */
public abstract class DomainException extends RuntimeException {

    public DomainException(String message) {
        super(message);
    }

    public DomainException(String message, Throwable cause) {
        super(message, cause);
    }
}
