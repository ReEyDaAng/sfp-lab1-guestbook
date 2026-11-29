package ua.sumdu.bookcatalog.web.api;

import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.boot.web.servlet.ServletRegistrationBean;
import org.springframework.context.ApplicationContext;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.DispatcherServlet;
import org.springframework.web.servlet.HandlerMapping;
import org.springframework.web.servlet.mvc.method.annotation.RequestMappingHandlerMapping;

import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * GET /api/mvc — як влаштовано MVC у застосунку: реєстрація DispatcherServlet,
 * режим @EnableWebMvc і таблиця маршрутів, яку DispatcherServlet використовує для диспетчеризації.
 */
@RestController
public class MvcInfoController {

    private static final String WEB_MVC_AUTOCONFIG =
            "org.springframework.boot.autoconfigure.web.servlet.WebMvcAutoConfiguration";

    private final ApplicationContext context;
    private final RequestMappingHandlerMapping handlerMapping;

    public MvcInfoController(ApplicationContext context,
                             @Qualifier("requestMappingHandlerMapping") RequestMappingHandlerMapping handlerMapping) {
        this.context = context;
        this.handlerMapping = handlerMapping;
    }

    public record Route(String methods, String path, String produces, String handler) {
    }

    @GetMapping("/api/mvc")
    public Map<String, Object> mvc() {
        var registration = (ServletRegistrationBean<?>) context.getBean("dispatcherServletRegistration");
        Map<String, Object> dispatcher = new LinkedHashMap<>();
        dispatcher.put("bean", context.getBean(DispatcherServlet.class).getClass().getName());
        dispatcher.put("servletName", registration.getServletName());
        dispatcher.put("urlMappings", registration.getUrlMappings());
        dispatcher.put("registeredBy", registration.getClass().getSimpleName() + " (DispatcherServletAutoConfiguration)");

        Map<String, Object> out = new LinkedHashMap<>();
        out.put("dispatcherServlet", dispatcher);
        out.put("enableWebMvc", !context.containsBeanDefinition(WEB_MVC_AUTOCONFIG));
        out.put("handlerMappings", context.getBeansOfType(HandlerMapping.class).keySet());
        out.put("routes", routes());
        return out;
    }

    /** Маршрути наших контролерів з RequestMappingHandlerMapping. */
    private List<Route> routes() {
        return handlerMapping.getHandlerMethods().entrySet().stream()
                .filter(e -> e.getValue().getBeanType().getName().startsWith("ua.sumdu.bookcatalog"))
                .map(e -> new Route(
                        String.join(",", e.getKey().getMethodsCondition().getMethods().stream().map(Enum::name).toList()),
                        String.join(",", e.getKey().getPatternValues()),
                        e.getKey().getProducesCondition().getProducibleMediaTypes().stream().findFirst()
                                .map(Object::toString).orElse(""),
                        e.getValue().getBeanType().getSimpleName() + "#" + e.getValue().getMethod().getName()))
                .sorted(Comparator.comparing(Route::path).thenComparing(Route::methods))
                .toList();
    }
}
