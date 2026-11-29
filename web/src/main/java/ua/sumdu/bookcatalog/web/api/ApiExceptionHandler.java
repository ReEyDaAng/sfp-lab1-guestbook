package ua.sumdu.bookcatalog.web.api;

import jakarta.servlet.http.HttpServletRequest;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.HttpMediaTypeNotSupportedException;
import org.springframework.web.HttpRequestMethodNotSupportedException;
import org.springframework.web.bind.MissingServletRequestParameterException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.web.servlet.NoHandlerFoundException;
import org.springframework.web.servlet.resource.NoResourceFoundException;
import ua.sumdu.bookcatalog.web.ApiError;
import ua.sumdu.bookcatalog.web.ApiErrors;

import java.util.stream.Collectors;

/**
 * Централізована обробка помилок REST-контролерів пакета api (лаб 6: HTML-контролери мають власний
 * UiExceptionHandler, який рендерить сторінку помилки замість JSON) (ExceptionHandlerExceptionResolver викликає
 * ці методи, коли контролер кидає виняток): та сама політика ApiErrors
 * (уніфікований JSON, WARN для 4xx, ERROR для 5xx), що й у Servlet/Javalin-версіях.
 */
@RestControllerAdvice(basePackages = "ua.sumdu.bookcatalog.web.api")
public class ApiExceptionHandler {

    @ExceptionHandler(MethodArgumentTypeMismatchException.class)
    public ResponseEntity<ApiError> typeMismatch(MethodArgumentTypeMismatchException e, HttpServletRequest req) {
        String type = e.getRequiredType() == null ? "value" : e.getRequiredType().getSimpleName();
        return respond(req, 400, "Parameter '" + e.getName() + "' must be " + type + ", got '" + e.getValue() + "'", e);
    }

    @ExceptionHandler(MissingServletRequestParameterException.class)
    public ResponseEntity<ApiError> missingParam(MissingServletRequestParameterException e, HttpServletRequest req) {
        return respond(req, 400, "Parameter '" + e.getParameterName() + "' is required", e);
    }

    @ExceptionHandler(HttpMessageNotReadableException.class)
    public ResponseEntity<ApiError> unreadable(HttpMessageNotReadableException e, HttpServletRequest req) {
        return respond(req, 400, "Malformed JSON body", e);
    }

    @ExceptionHandler(HttpMediaTypeNotSupportedException.class)
    public ResponseEntity<ApiError> mediaType(HttpMediaTypeNotSupportedException e, HttpServletRequest req) {
        return respond(req, 415, "Content-Type must be application/json", e);
    }

    @ExceptionHandler(HttpRequestMethodNotSupportedException.class)
    public ResponseEntity<ApiError> method(HttpRequestMethodNotSupportedException e, HttpServletRequest req) {
        String allowed = e.getSupportedHttpMethods() == null ? "" : e.getSupportedHttpMethods().stream()
                .map(HttpMethod::name).collect(Collectors.joining(", "));
        ResponseEntity<ApiError> r = respond(req, 405, "Method " + e.getMethod() + " is not supported here, use " + allowed, e);
        return ResponseEntity.status(405).header(HttpHeaders.ALLOW, allowed)
                .contentType(MediaType.APPLICATION_JSON).body(r.getBody());
    }

    /** Жоден HandlerMapping не знайшов обробника (DispatcherServlet кидає виняток замість 404-сторінки). */
    @ExceptionHandler(NoHandlerFoundException.class)
    public ResponseEntity<ApiError> noHandler(NoHandlerFoundException e, HttpServletRequest req) {
        return respond(req, 404, "Resource " + req.getRequestURI() + " not found", e);
    }

    /** Невідомий шлях дійшов до обробника статики (/** у WebConfig) і файл не знайдено. */
    @ExceptionHandler(NoResourceFoundException.class)
    public ResponseEntity<ApiError> noResource(NoResourceFoundException e, HttpServletRequest req) {
        return respond(req, 404, "Resource " + req.getRequestURI() + " not found", e);
    }

    /** Доменні винятки (400/404/409) і все інше (500). */
    @ExceptionHandler(Exception.class)
    public ResponseEntity<ApiError> other(Exception e, HttpServletRequest req) {
        ApiErrors.Resolved r = ApiErrors.resolve(e);
        return respond(req, r.status(), r.message(), e);
    }

    private static ResponseEntity<ApiError> respond(HttpServletRequest req, int status, String message, Exception e) {
        String target = req.getMethod() + " " + req.getRequestURI()
                + (req.getQueryString() == null ? "" : "?" + req.getQueryString());
        ApiError body = ApiErrors.report(target, req.getRequestURI(), status, message, e);
        return ResponseEntity.status(status).contentType(MediaType.APPLICATION_JSON).body(body);
    }
}
