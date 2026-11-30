package ua.sumdu.bookcatalog.web.config;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.converter.HttpMessageConverter;
import org.springframework.http.converter.json.MappingJackson2HttpMessageConverter;
import org.springframework.web.servlet.config.annotation.EnableWebMvc;
import org.springframework.web.servlet.config.annotation.InterceptorRegistry;
import org.springframework.web.servlet.config.annotation.ResourceHandlerRegistry;
import org.springframework.web.servlet.config.annotation.ViewControllerRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;
import ua.sumdu.bookcatalog.web.support.RequestLoggingInterceptor;

import java.util.List;

/**
 * Конфігурація Spring MVC в анотаційному режимі.
 * <p>
 * {@code @EnableWebMvc} імпортує DelegatingWebMvcConfiguration — повну MVC-інфраструктуру
 * (RequestMappingHandlerMapping, RequestMappingHandlerAdapter, ExceptionHandlerExceptionResolver тощо).
 * При цьому автоконфігурація MVC Spring Boot (WebMvcAutoConfiguration) вимикається, тож усе,
 * що раніше Boot робив сам, задається тут явно: статичні ресурси, сторінка "/",
 * налаштований Jackson і перехоплювачі. View-імена (лаб 6) розв'язує ThymeleafViewResolver —
 * його створює ThymeleafAutoConfiguration, яка від @EnableWebMvc не залежить. Сам DispatcherServlet і далі реєструє
 * DispatcherServletAutoConfiguration — вона від @EnableWebMvc не залежить.
 */
@Configuration
@EnableWebMvc
public class WebConfig implements WebMvcConfigurer {

    private final ObjectMapper objectMapper;
    private final RequestLoggingInterceptor requestLogging;

    /** ObjectMapper — бін JacksonAutoConfiguration (з налаштуваннями spring.jackson.*). */
    public WebConfig(ObjectMapper objectMapper, RequestLoggingInterceptor requestLogging) {
        this.objectMapper = objectMapper;
        this.requestLogging = requestLogging;
    }

    /** Перехоплювач журналу — лише для маршрутів контролерів, без статичних файлів. */
    @Override
    public void addInterceptors(InterceptorRegistry registry) {
        registry.addInterceptor(requestLogging).addPathPatterns("/books/**", "/comments/**", "/users/**", "/api/**");
    }

    /** Без WebMvcAutoConfiguration статику з classpath:/static треба зареєструвати вручну. */
    @Override
    public void addResourceHandlers(ResourceHandlerRegistry registry) {
        registry.addResourceHandler("/**").addResourceLocations("classpath:/static/");
    }

    /** GET / → перенаправлення на список книг. */
    @Override
    public void addViewControllers(ViewControllerRegistry registry) {
        registry.addRedirectViewController("/", "/books");
    }

    /**
     * @EnableWebMvc створює власний Jackson-конвертер із ObjectMapper за замовчуванням,
     * тож Instant серіалізувався б як число. Підставляємо ObjectMapper Spring Boot.
     */
    @Override
    public void extendMessageConverters(List<HttpMessageConverter<?>> converters) {
        converters.stream()
                .filter(MappingJackson2HttpMessageConverter.class::isInstance)
                .map(MappingJackson2HttpMessageConverter.class::cast)
                .forEach(c -> c.setObjectMapper(objectMapper));
    }
}
