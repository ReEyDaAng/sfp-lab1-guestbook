package ua.sumdu.bookcatalog.web.mail;

import jakarta.mail.BodyPart;
import jakarta.mail.Multipart;
import jakarta.mail.Part;

/** Дістає декодовану HTML-частину з MIME-листа. */
final class MailTestSupport {

    private MailTestSupport() {
    }

    static String html(Part part) throws Exception {
        if (part.isMimeType("text/html")) return (String) part.getContent();
        if (part.isMimeType("multipart/*")) {
            Multipart mp = (Multipart) part.getContent();
            for (int i = 0; i < mp.getCount(); i++) {
                BodyPart bp = mp.getBodyPart(i);
                String html = html(bp);
                if (html != null) return html;
            }
        }
        return null;
    }
}
