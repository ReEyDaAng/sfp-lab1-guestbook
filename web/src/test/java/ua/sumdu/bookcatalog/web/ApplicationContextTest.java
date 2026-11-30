package ua.sumdu.bookcatalog.web;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.ApplicationContext;
import ua.sumdu.bookcatalog.core.port.CatalogRepositoryPort;
import ua.sumdu.bookcatalog.core.port.CommentRepositoryPort;
import ua.sumdu.bookcatalog.core.port.UserRepositoryPort;
import ua.sumdu.bookcatalog.core.service.CatalogService;
import ua.sumdu.bookcatalog.core.service.CommentService;
import ua.sumdu.bookcatalog.web.api.BooksApiController;
import ua.sumdu.bookcatalog.web.config.CatalogProperties;
import ua.sumdu.bookcatalog.web.support.BeanInventory;

import java.time.Clock;
import java.time.Duration;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Перевірка IoC-контейнера: які біни створено, звідки взялися їхні залежності
 * і чи прочитано параметри з конфігурації. Тестові властивості перевизначають application.yaml.
 */
@SpringBootTest(properties = {
        "spring.datasource.url=jdbc:h2:mem:context-test;DB_CLOSE_DELAY=-1",
        "catalog.comments.delete-window=90m",
        "catalog.default-page-size=5"
})
class ApplicationContextTest {

    @Autowired
    private ApplicationContext context;

    @Autowired
    private CommentService commentService;

    @Autowired
    private CatalogProperties props;

    @Test
    void portsAreImplementedByPersistenceBeansFoundByComponentScan() {
        // web не імпортує persistence: перевіряємо за іменем класу
        assertEquals("ua.sumdu.bookcatalog.persistence.JpaCatalogRepository",
                org.springframework.util.ClassUtils.getUserClass(context.getBean(CatalogRepositoryPort.class)).getName());
        assertEquals("ua.sumdu.bookcatalog.persistence.JpaCommentRepository",
                org.springframework.util.ClassUtils.getUserClass(context.getBean(CommentRepositoryPort.class)).getName());
        assertEquals("ua.sumdu.bookcatalog.persistence.JpaUserRepository",
                org.springframework.util.ClassUtils.getUserClass(context.getBean(UserRepositoryPort.class)).getName());
        // Лаб 8: автоконфігурація Flyway і JPA; Spring Data створив біни-реалізації інтерфейсів JpaRepository
        assertNotNull(context.getBean("flyway"));
        assertNotNull(context.getBean("entityManagerFactory"));
        assertTrue(context.containsBean("bookRepository") && context.containsBean("userRepository")
                && context.containsBean("commentRepository"));
    }

    @Test
    void domainServicesAreSingletonBeansFromBeanMethods() {
        assertSame(context.getBean(CatalogService.class), context.getBean(CatalogService.class));
        assertNotNull(context.getBean(Clock.class));
        assertEquals("serviceConfig",
                ((org.springframework.context.ConfigurableApplicationContext) context).getBeanFactory()
                        .getBeanDefinition("commentService").getFactoryBeanName());
    }

    @Test
    void propertiesAreBoundAndInjected() {
        assertEquals(Duration.ofMinutes(90), props.comments().deleteWindow());
        assertEquals(Duration.ofMinutes(90), commentService.deleteWindow(), "value from properties reached core service");
        assertEquals(5, props.defaultPageSize());
        assertEquals("book-catalog", context.getEnvironment().getProperty("spring.application.name"));
    }

    @Test
    void controllerReceivesDependenciesAndInventoryListsOurBeans() {
        assertNotNull(context.getBean(BooksApiController.class));
        var names = context.getBean(BeanInventory.class).applicationBeans().stream().map(BeanInventory.BeanInfo::name).toList();
        assertTrue(names.containsAll(java.util.List.of("booksApiController", "booksPageController", "catalogService", "commentService", "clock",
                "jpaCatalogRepository", "jpaCommentRepository", "jpaUserRepository", "userService", "usersPageController",
                "mailService", "emailTemplateProcessor", "databaseUserDetailsService", "authController")), names.toString());
    }

    /** Лаб 8: @jakarta.transaction.Transactional у core → Spring обгортає сервіс транзакційним проксі. */
    @Test
    void transactionalCoreServiceIsProxied() {
        assertTrue(org.springframework.aop.support.AopUtils.isAopProxy(commentService));
        assertTrue(org.springframework.aop.support.AopUtils.isAopProxy(context.getBean(CatalogService.class)));
    }

    /** Лаб 9: два ланцюги фільтрів Spring Security, власний UserDetailsService і BCrypt. */
    @Test
    void securityBeans() {
        assertEquals(2, context.getBeansOfType(org.springframework.security.web.SecurityFilterChain.class).size());
        assertTrue(context.getBean(org.springframework.security.core.userdetails.UserDetailsService.class)
                instanceof ua.sumdu.bookcatalog.web.security.DatabaseUserDetailsService);
        assertTrue(context.getBean(org.springframework.security.crypto.password.PasswordEncoder.class)
                instanceof org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder);
    }
}
