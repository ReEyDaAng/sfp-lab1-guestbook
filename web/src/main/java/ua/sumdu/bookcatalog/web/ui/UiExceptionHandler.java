package ua.sumdu.bookcatalog.web.ui;

import jakarta.servlet.http.HttpServletRequest;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.web.servlet.ModelAndView;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.web.servlet.FlashMap;
import org.springframework.web.servlet.support.RequestContextUtils;
import ua.sumdu.bookcatalog.core.error.BusinessRuleViolationException;
import ua.sumdu.bookcatalog.web.ApiError;
import ua.sumdu.bookcatalog.web.ApiErrors;

/**
 * Обробка помилок HTML-контролерів: замість JSON рендериться шаблон error.html
 * (той самий, що використовує сторінка помилок Spring Boot для невідомих адрес).
 */
@ControllerAdvice(basePackages = "ua.sumdu.bookcatalog.web.ui")
public class UiExceptionHandler {

    private static final Logger log = LoggerFactory.getLogger(UiExceptionHandler.class);


    @ExceptionHandler(MethodArgumentTypeMismatchException.class)
    public ModelAndView typeMismatch(MethodArgumentTypeMismatchException e, HttpServletRequest req) {
        return page(req, 400, "Parameter '" + e.getName() + "' has invalid value '" + e.getValue() + "'", e);
    }

    /**
     * Лаб 10 (+20 %): порушення бізнес-правил (відгук старший за 24 год тощо) — Post/Redirect/Get:
     * повідомлення кладеться у flash-атрибути, а браузер перенаправляється на сторінку /oops,
     * з якої можна повернутися туди, звідки прийшов запит.
     */
    @ExceptionHandler(BusinessRuleViolationException.class)
    public ModelAndView businessRule(BusinessRuleViolationException e, HttpServletRequest req) {
        log.info("UI action rejected {} {} -> redirect:/oops ({})", req.getMethod(), req.getRequestURI(), e.getMessage());
        FlashMap flash = RequestContextUtils.getOutputFlashMap(req);
        flash.put("errorMessage", e.getMessage());
        String referer = req.getHeader("Referer");
        flash.put("backUrl", referer != null && !referer.isBlank() ? referer : "/books");
        return new ModelAndView("redirect:/oops");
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
