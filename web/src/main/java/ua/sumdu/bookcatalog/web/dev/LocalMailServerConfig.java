package ua.sumdu.bookcatalog.web.dev;

import com.icegreen.greenmail.configuration.GreenMailConfiguration;
import com.icegreen.greenmail.util.GreenMail;
import com.icegreen.greenmail.util.ServerSetup;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Profile;

/**
 * Профіль local-mail: вбудований SMTP-сервер GreenMail на localhost:3025.
 * Дає змогу перевірити реальну SMTP-відправку листів без облікового запису Gmail.
 */
@Configuration
@Profile("local-mail")
public class LocalMailServerConfig {

    public static final int SMTP_PORT = 3025;

    @Bean(initMethod = "start", destroyMethod = "stop")
    public GreenMail greenMail() {
        return new GreenMail(new ServerSetup(SMTP_PORT, "127.0.0.1", ServerSetup.PROTOCOL_SMTP))
                .withConfiguration(GreenMailConfiguration.aConfig().withUser("bookapp@localhost", "secret"));
    }
}
