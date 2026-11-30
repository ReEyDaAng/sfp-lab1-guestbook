package ua.sumdu.bookcatalog.web.mail;

import jakarta.mail.internet.MimeMessage;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.MimeMessageHelper;
import org.springframework.stereotype.Service;
import ua.sumdu.bookcatalog.core.model.Book;

import java.time.Clock;
import java.time.LocalDateTime;
import java.time.Year;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.HashMap;
import java.util.Map;

/**
 * Формує HTML-лист через FreeMarker і надсилає його через SMTP (Gmail або тестовий сервер).
 * Збій пошти не скасовує додавання книги: результат повертається контролеру і пишеться в журнал.
 */
@Service
public class MailService {

    public static final String SUBJECT = "Нова книга в каталозі";
    private static final DateTimeFormatter DATE = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");
    private static final Logger log = LoggerFactory.getLogger(MailService.class);

    public enum Result { SENT, SKIPPED, FAILED }

    private final JavaMailSender mailSender;
    private final EmailTemplateProcessor templateProcessor;
    private final MailProperties props;
    private final Clock clock;

    public MailService(JavaMailSender mailSender, EmailTemplateProcessor templateProcessor,
                       MailProperties props, Clock clock) {
        this.mailSender = mailSender;
        this.templateProcessor = templateProcessor;
        this.props = props;
        this.clock = clock;
    }

    /** Модель шаблону new_book.ftl. */
    Map<String, Object> newBookModel(Book book) {
        Map<String, Object> model = new HashMap<>();
        model.put("title", book.title());
        model.put("author", book.author());
        model.put("year", book.year());
        model.put("added", LocalDateTime.ofInstant(clock.instant(), ZoneId.systemDefault()).format(DATE));
        model.put("currentYear", Year.now(clock).getValue());
        model.put("bookUrl", props.baseUrl() + "/books/" + book.id());
        model.put("logoUrl", props.logoUrl());
        return model;
    }

    public Result sendNewBookEmail(Book book) {
        if (!props.configured()) {
            log.warn("E-mail not sent: recipient/sender not configured (set MAIL_USERNAME, MAIL_PASSWORD, MAIL_TO)");
            return Result.SKIPPED;
        }
        String html = templateProcessor.process("new_book.ftl", newBookModel(book));
        try {
            MimeMessage message = mailSender.createMimeMessage();
            MimeMessageHelper helper = new MimeMessageHelper(message, MimeMessageHelper.MULTIPART_MODE_MIXED_RELATED, "UTF-8");
            helper.setTo(props.to());
            helper.setFrom(props.from());
            helper.setSubject(SUBJECT);
            helper.setText(html, true);
            mailSender.send(message);
            log.info("E-mail sent: subject='{}', to={}, bookId={}, title='{}', html={} chars",
                    SUBJECT, props.to(), book.id(), book.title(), html.length());
            return Result.SENT;
        } catch (Exception e) {
            // напр. MailAuthenticationException при неправильному App Password
            log.error("E-mail sending failed for book {}: {}", book.id(), e.getMessage());
            return Result.FAILED;
        }
    }

    // ---------- Лаб 9: підтвердження реєстрації ----------

    public static final String CONFIRM_SUBJECT = "Підтвердження реєстрації в каталозі книг";

    public String baseUrl() {
        return props.baseUrl();
    }

    /** Лист із посиланням /confirm?code=… на адресу, вказану під час реєстрації. */
    public Result sendConfirmationEmail(String to, String username, String confirmUrl) {
        if (!props.canSend()) {
            log.warn("Confirmation e-mail not sent: sender is not configured (set MAIL_USERNAME, MAIL_PASSWORD)");
            return Result.SKIPPED;
        }
        Map<String, Object> model = new HashMap<>();
        model.put("username", username);
        model.put("confirmUrl", confirmUrl);
        model.put("logoUrl", props.logoUrl());
        model.put("currentYear", Year.now(clock).getValue());
        String html = templateProcessor.process("confirm.ftl", model);
        try {
            MimeMessage message = mailSender.createMimeMessage();
            MimeMessageHelper helper = new MimeMessageHelper(message, MimeMessageHelper.MULTIPART_MODE_MIXED_RELATED, "UTF-8");
            helper.setTo(to);
            helper.setFrom(props.from());
            helper.setSubject(CONFIRM_SUBJECT);
            helper.setText(html, true);
            mailSender.send(message);
            log.info("Confirmation e-mail sent: to={}, user='{}'", to, username);
            return Result.SENT;
        } catch (Exception e) {
            log.error("Confirmation e-mail sending failed for '{}': {}", username, e.getMessage());
            return Result.FAILED;
        }
    }
}
