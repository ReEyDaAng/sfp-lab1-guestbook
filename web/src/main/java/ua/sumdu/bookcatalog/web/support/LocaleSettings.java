package ua.sumdu.bookcatalog.web.support;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.LocaleResolver;
import org.springframework.web.servlet.i18n.AcceptHeaderLocaleResolver;

import java.util.List;
import java.util.Locale;

/**
 * Налаштування визначення мови (i18n). З @EnableWebMvc бін localeResolver оголошує
 * WebMvcConfigurationSupport — це AcceptHeaderLocaleResolver: мова береться із заголовка
 * Accept-Language (налаштувань мови браузера). Тут лише задаються підтримувані мови
 * і мова за замовчуванням для браузерів з іншою мовою.
 */
@Component
public class LocaleSettings {

    private static final Logger log = LoggerFactory.getLogger(LocaleSettings.class);

    public static final Locale UKRAINIAN = Locale.forLanguageTag("uk");
    public static final List<Locale> SUPPORTED = List.of(UKRAINIAN, Locale.ENGLISH);

    public LocaleSettings(LocaleResolver localeResolver) {
        if (localeResolver instanceof AcceptHeaderLocaleResolver r) {
            r.setSupportedLocales(SUPPORTED);
            r.setDefaultLocale(UKRAINIAN);
            log.info("Locale from Accept-Language, supported: {}, default: {}", SUPPORTED, UKRAINIAN);
        }
    }
}
