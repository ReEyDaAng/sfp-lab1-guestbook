package ua.sumdu.bookcatalog.web.mail;

import freemarker.core.HTMLOutputFormat;
import freemarker.template.TemplateExceptionHandler;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.util.Locale;

/**
 * Окрема конфігурація FreeMarker для e-mail шаблонів (сторінки сайту рендерить Thymeleaf).
 * Шаблони листів лежать у classpath:/templates/email/ (new_book.ftl, layout/header.ftl, layout/footer.ftl).
 */
@Configuration
public class EmailFreemarkerConfig {

    public static final String TEMPLATE_PATH = "/templates/email/";

    @Bean
    public freemarker.template.Configuration freemarkerEmailConfig() {
        freemarker.template.Configuration cfg =
                new freemarker.template.Configuration(freemarker.template.Configuration.VERSION_2_3_32);
        cfg.setClassLoaderForTemplateLoading(getClass().getClassLoader(), TEMPLATE_PATH);
        cfg.setDefaultEncoding("UTF-8");
        cfg.setLocale(Locale.forLanguageTag("uk"));
        // ${...} екранує HTML: назва книги з "<script>" не зламає і не «заразить» лист
        cfg.setOutputFormat(HTMLOutputFormat.INSTANCE);
        // числа без розділювачів тисяч: 1798, а не "1 798"
        cfg.setNumberFormat("computer");
        // помилка шаблону — виняток у Java-коді, а не напівготовий лист
        cfg.setTemplateExceptionHandler(TemplateExceptionHandler.RETHROW_HANDLER);
        cfg.setLogTemplateExceptions(false);
        return cfg;
    }
}
