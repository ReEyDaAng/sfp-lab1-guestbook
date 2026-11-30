package ua.sumdu.bookcatalog.web.ui;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.security.authentication.AnonymousAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import ua.sumdu.bookcatalog.core.error.DomainException;
import ua.sumdu.bookcatalog.core.error.DuplicateUserException;
import ua.sumdu.bookcatalog.core.error.ValidationException;
import ua.sumdu.bookcatalog.core.model.Registration;
import ua.sumdu.bookcatalog.core.model.User;
import ua.sumdu.bookcatalog.core.service.UserService;
import ua.sumdu.bookcatalog.web.config.CatalogProperties;
import ua.sumdu.bookcatalog.web.mail.MailService;
import ua.sumdu.bookcatalog.web.security.SecurityAudit;

/**
 * Лаб 9: сторінки входу й реєстрації та підтвердження e-mail.
 * POST /login і POST /logout обробляє не контролер, а фільтри Spring Security
 * (UsernamePasswordAuthenticationFilter, LogoutFilter).
 */
@Controller
public class AuthController {

    private static final Logger log = LoggerFactory.getLogger(AuthController.class);

    private final UserService users;
    private final MailService mail;
    private final CatalogProperties props;

    public AuthController(UserService users, MailService mail, CatalogProperties props) {
        this.users = users;
        this.mail = mail;
        this.props = props;
    }

    /** templates/auth/login.html; повідомлення обираються за параметрами ?error, ?logout, ?disabled тощо. */
    @GetMapping("/login")
    public String login(Authentication auth) {
        return isLoggedIn(auth) ? "redirect:/books" : "auth/login";
    }

    @GetMapping("/register")
    public String registerForm(Authentication auth, Model model) {
        if (isLoggedIn(auth)) return "redirect:/books";
        model.addAttribute("form", new RegisterForm());
        return "auth/register";
    }

    @PostMapping("/register")
    public String register(@Valid @ModelAttribute("form") RegisterForm form, BindingResult binding,
                           HttpServletRequest req) {
        if (form.getPassword() != null && !form.getPassword().equals(form.getConfirmPassword())) {
            binding.rejectValue("confirmPassword", "register.passwordMismatch");
        }
        if (binding.hasErrors()) {
            return "auth/register";
        }
        Registration r;
        try {
            r = users.register(form.getUsername(), form.getEmail(), form.getPassword(),
                    props.security().requireEmailConfirmation());
        } catch (DuplicateUserException e) {
            binding.rejectValue(e.field(), "register.taken." + e.field());
            return "auth/register";
        } catch (ValidationException e) {
            binding.reject("register.rejected", new Object[]{e.getMessage()}, e.getMessage());
            return "auth/register";
        }
        SecurityAudit.registered(r.user().username(), r.needsConfirmation(), req.getRemoteAddr());
        if (!r.needsConfirmation()) {
            return "redirect:/login?registered";
        }
        String link = mailBaseUrl() + "/confirm?code=" + r.confirmationCode();
        MailService.Result sent = mail.sendConfirmationEmail(r.email(), r.user().username(), link);
        if (sent != MailService.Result.SENT) {
            // без SMTP (локальна розробка) посилання лишається лише в журналі сервера
            log.warn("Confirmation e-mail for '{}' was not sent ({}); confirmation link: {}", r.user().username(), sent, link);
            return "redirect:/login?registered&mail=failed";
        }
        return "redirect:/login?registered&mail=sent";
    }

    /** Посилання з листа: /confirm?code=… → акаунт активовано → сторінка входу. */
    @GetMapping("/confirm")
    public String confirm(@RequestParam(required = false) String code, HttpServletRequest req) {
        try {
            User u = users.confirm(code);
            SecurityAudit.confirmed(u.username(), req.getRemoteAddr());
            return "redirect:/login?confirmed";
        } catch (DomainException e) {
            log.warn("E-mail confirmation failed: {}", e.getMessage());
            return "redirect:/login?confirmError";
        }
    }

    private String mailBaseUrl() {
        return mail.baseUrl();
    }

    private static boolean isLoggedIn(Authentication auth) {
        return auth != null && auth.isAuthenticated() && !(auth instanceof AnonymousAuthenticationToken);
    }
}
