package ua.sumdu.bookcatalog.web;

/** Помилка рівня HTTP-протоколу (не домену): невідомий шлях, метод, тип вмісту, зламаний JSON. */
public class HttpException extends RuntimeException {

    private final int status;

    public HttpException(int status, String message) {
        super(message);
        this.status = status;
    }

    public int status() {
        return status;
    }
}
