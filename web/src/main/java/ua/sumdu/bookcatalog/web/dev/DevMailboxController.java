package ua.sumdu.bookcatalog.web.dev;

import com.icegreen.greenmail.util.GreenMail;
import jakarta.mail.BodyPart;
import jakarta.mail.Multipart;
import jakarta.mail.Part;
import jakarta.mail.internet.MimeMessage;
import org.springframework.context.annotation.Profile;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;

import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;

/**
 * Скринька тестового SMTP-сервера (лише профіль local-mail): список отриманих листів
 * і HTML-вміст листа так, як його надіслав MailService (MIME-повідомлення з GreenMail).
 */
@Controller
@Profile("local-mail")
@RequestMapping("/dev/mailbox")
public class DevMailboxController {

    private static final DateTimeFormatter DATE = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

    private final GreenMail greenMail;

    public DevMailboxController(GreenMail greenMail) {
        this.greenMail = greenMail;
    }

    public record MessageRow(int index, String subject, String from, String to, String date, int size) {
    }

    @GetMapping
    public String inbox(@RequestParam(required = false) Integer open, Model model) throws Exception {
        MimeMessage[] messages = greenMail.getReceivedMessages();
        List<MessageRow> rows = new ArrayList<>();
        for (int i = messages.length - 1; i >= 0; i--) {
            MimeMessage m = messages[i];
            rows.add(new MessageRow(i, m.getSubject(), m.getFrom()[0].toString(),
                    String.join(", ", java.util.Arrays.stream(m.getAllRecipients()).map(Object::toString).toList()),
                    m.getSentDate().toInstant().atZone(ZoneId.systemDefault()).format(DATE), m.getSize()));
        }
        model.addAttribute("messages", rows);
        model.addAttribute("open", open != null ? open : (messages.length > 0 ? messages.length - 1 : null));
        return "dev-mailbox";
    }

    /** HTML-частина листа (те, що показав би поштовий клієнт). */
    @GetMapping(value = "/{index}", produces = MediaType.TEXT_HTML_VALUE + ";charset=UTF-8")
    public ResponseEntity<String> message(@PathVariable int index) throws Exception {
        MimeMessage[] messages = greenMail.getReceivedMessages();
        if (index < 0 || index >= messages.length) return ResponseEntity.notFound().build();
        String html = findHtml(messages[index]);
        return html == null ? ResponseEntity.notFound().build() : ResponseEntity.ok(html);
    }

    private static String findHtml(Part part) throws Exception {
        if (part.isMimeType("text/html")) return (String) part.getContent();
        if (part.isMimeType("multipart/*")) {
            Multipart mp = (Multipart) part.getContent();
            for (int i = 0; i < mp.getCount(); i++) {
                BodyPart bp = mp.getBodyPart(i);
                String html = findHtml(bp);
                if (html != null) return html;
            }
        }
        return null;
    }
}
