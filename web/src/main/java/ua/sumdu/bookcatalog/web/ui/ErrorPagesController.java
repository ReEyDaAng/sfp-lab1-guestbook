package ua.sumdu.bookcatalog.web.ui;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.RequestMapping;

/**
 * Лаб 9: окремі сторінки /403 і /404. На /403 робить forward WebAccessDeniedHandler,
 * а templates/error/404.html Spring Boot також використовує для невідомих адрес.
 */
@Controller
public class ErrorPagesController {

    @RequestMapping("/403")
    public String forbidden(HttpServletRequest req, HttpServletResponse res, Model model) {
        res.setStatus(403);
        Object original = req.getAttribute("jakarta.servlet.forward.request_uri");
        model.addAttribute("path", original != null ? original : req.getRequestURI());
        return "error/403";
    }

    @RequestMapping("/404")
    public String notFound(HttpServletRequest req, HttpServletResponse res, Model model) {
        res.setStatus(404);
        model.addAttribute("path", req.getRequestURI());
        return "error/404";
    }

    /** Лаб 10: сторінка з повідомленням про помилку після редіректу (flash-атрибути errorMessage, backUrl). */
    @RequestMapping("/oops")
    public String oops(Model model) {
        if (!model.containsAttribute("errorMessage")) {
            return "redirect:/books";   // пряме відкриття без повідомлення
        }
        return "error/message";
    }
}
