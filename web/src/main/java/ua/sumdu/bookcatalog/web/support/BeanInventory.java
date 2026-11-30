package ua.sumdu.bookcatalog.web.support;

import jakarta.annotation.PreDestroy;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.config.BeanDefinition;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.ConfigurableApplicationContext;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;
import org.springframework.stereotype.Service;
import org.springframework.util.ClassUtils;

import java.util.Arrays;
import java.util.List;
import java.util.Objects;

/**
 * Прикладний сервіс (@Service): перелік бінів застосунку для /api/about і журналу старту. Після старту (ApplicationReadyEvent) пише в журнал, які біни створив
 * контейнер і хто від кого залежить — так перевіряється правильність завантаження та зв'язування бінів.
 */
@Service
public class BeanInventory {

    private static final Logger log = LoggerFactory.getLogger(BeanInventory.class);

    private final ConfigurableApplicationContext context;

    public BeanInventory(ConfigurableApplicationContext context) {
        this.context = context;
    }

    public record BeanInfo(String name, String type, String scope, String declaredBy, List<String> dependsOn) {
    }

    /** Біни з пакетів ua.sumdu.bookcatalog і біни, оголошені @Bean-методами нашої конфігурації. */
    public List<BeanInfo> applicationBeans() {
        var factory = context.getBeanFactory();
        return Arrays.stream(context.getBeanDefinitionNames())
                .map(name -> {
                    BeanDefinition def = factory.getBeanDefinition(name);
                    // getUserClass: для CGLIB-проксі (@Configuration, @Repository) беремо оригінальний клас
                    Class<?> type = context.getType(name) == null ? null : ClassUtils.getUserClass(context.getType(name));
                    String typeName = type == null ? "?" : type.getName().replaceFirst("\\$\\$SpringCGLIB.*", "");
                    boolean fromOurConfig = "serviceConfig".equals(def.getFactoryBeanName());
                    if (!typeName.startsWith("ua.sumdu.bookcatalog") && !fromOurConfig) return null;
                    String declaredBy = fromOurConfig ? "@Bean " + def.getFactoryMethodName() + "()" : stereotype(type);
                    String scope = def.getScope() == null || def.getScope().isEmpty() ? "singleton" : def.getScope();
                    return new BeanInfo(name, typeName, scope, declaredBy,
                            Arrays.stream(factory.getDependenciesForBean(name)).map(BeanInventory::shortName).toList());
                })
                .filter(Objects::nonNull)
                .toList();
    }

    @EventListener(ApplicationReadyEvent.class)
    public void logBeans() {
        List<BeanInfo> beans = applicationBeans();
        log.info("Application beans ({} of {} in context):", beans.size(), context.getBeanDefinitionCount());
        for (BeanInfo b : beans) {
            log.info("  {} [{}] {} <- {}", b.name(), b.declaredBy(), simple(b.type()), b.dependsOn());
        }
    }

    @PreDestroy
    public void onShutdown() {
        log.info("@PreDestroy: context closing, {} application beans will be destroyed", applicationBeans().size());
    }

    private static String stereotype(Class<?> type) {
        if (type == null) return "?";
        for (var a : List.of(
                org.springframework.web.bind.annotation.RestControllerAdvice.class,
                org.springframework.web.bind.annotation.RestController.class,
                org.springframework.stereotype.Controller.class,
                org.springframework.stereotype.Repository.class,
                org.springframework.stereotype.Service.class,
                org.springframework.context.annotation.Configuration.class,
                org.springframework.boot.context.properties.ConfigurationProperties.class,
                org.springframework.boot.autoconfigure.SpringBootApplication.class,
                Component.class)) {
            if (type.isAnnotationPresent(a)) return "@" + a.getSimpleName();
        }
        return "bean";
    }

    /** "catalog-ua.sumdu...CatalogProperties" → "CatalogProperties", "org...ApplicationContext" → "ApplicationContext". */
    private static String shortName(String beanName) {
        return beanName.contains(".") ? beanName.substring(beanName.lastIndexOf('.') + 1) : beanName;
    }

    private static String simple(String fqcn) {
        return fqcn.substring(fqcn.lastIndexOf('.') + 1);
    }
}
