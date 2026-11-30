package ua.sumdu.bookcatalog.web.ui;

import jakarta.servlet.http.HttpServletRequest;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.web.servlet.ModelAndView;
import ua.sumdu.bookcatalog.web.ApiError;
import ua.sumdu.bookcatalog.web.ApiErrors;

/**
 * Обробка помилок HTML-контролерів: замість JSON рендериться шаблон error.html
 * (той самий, що використовує сторінка помилок Spring Boot для невідомих адрес).
 */
@ControllerAdvice(basePackages = "ua.sumdu.bookcatalog.web.ui")
public class UiExceptionHandler {

    @ExceptionHandler(MethodArgumentTypeMismatchException.class)
    public ModelAndView typeMismatch(MethodArgumentTypeMismatchException e, HttpServletRequest req) {
        return page(req, 400, "Parameter '" + e.getName() + "' has invalid value '" + e.getValue() + "'", e);
    }

    @ExceptionHandler(Exception.class)
    public ModelAndView other(Exception e, HttpServletRequest req) {
        ApiErrors.Resolved r = ApiErrors.resolve(e); // NotFound → 404, Validation → 400, решта → 500
        return page(req, r.status(), r.message(), e);
    }

    private static ModelAndView page(HttpServletRequest req, int status, String message, Exception e) {
        String target = req.getMethod() + " " + req.getRequestURI();
        ApiError error = ApiErrors.report(target, req.getRequestURI(), status, message, e);
        // Лаб 9: окремі сторінки 403 і 404, решта кодів — загальна error.html
        String view = switch (status) {
            case 403 -> "error/403";
            case 404 -> "error/404";
            default -> "error";
        };
        ModelAndView mav = new ModelAndView(view);
        mav.setStatus(HttpStatus.valueOf(status));
        mav.addObject("status", error.status());
        mav.addObject("error", error.error());
        mav.addObject("message", error.message());
        mav.addObject("path", error.path());
        return mav;
    }
}
