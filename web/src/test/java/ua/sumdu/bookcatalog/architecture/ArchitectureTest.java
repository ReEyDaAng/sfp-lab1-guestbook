package ua.sumdu.bookcatalog.architecture;

import com.tngtech.archunit.core.importer.ImportOption;
import com.tngtech.archunit.junit.AnalyzeClasses;
import com.tngtech.archunit.junit.ArchTest;
import com.tngtech.archunit.lang.ArchRule;
import jakarta.servlet.http.HttpServlet;
import org.springframework.context.annotation.Configuration;
import org.springframework.stereotype.Controller;
import org.springframework.stereotype.Repository;
import org.springframework.web.bind.annotation.RestController;
import ua.sumdu.bookcatalog.core.port.CatalogRepositoryPort;
import ua.sumdu.bookcatalog.core.port.CommentRepositoryPort;
import ua.sumdu.bookcatalog.core.port.UserRepositoryPort;

import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.classes;
import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.constructors;
import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.noClasses;
import static com.tngtech.archunit.library.Architectures.layeredArchitecture;

/**
 * Архітектурні правила. Тест лежить у модулі web, бо лише на його test-classpath
 * присутні всі три модулі (persistence потрапляє туди через runtime-залежність).
 */
@AnalyzeClasses(packages = "ua.sumdu.bookcatalog", importOptions = ImportOption.DoNotIncludeTests.class)
class ArchitectureTest {

    private static final String CORE = "ua.sumdu.bookcatalog.core..";
    private static final String PERSISTENCE = "ua.sumdu.bookcatalog.persistence..";
    private static final String WEB = "ua.sumdu.bookcatalog.web..";

    @ArchTest
    static final ArchRule web_does_not_depend_on_persistence =
            noClasses().that().resideInAPackage(WEB)
                    .should().dependOnClassesThat().resideInAPackage(PERSISTENCE)
                    .because("web works with persistence only through ports declared in core");

    @ArchTest
    static final ArchRule core_does_not_depend_on_servlet_or_jdbc =
            noClasses().that().resideInAPackage(CORE)
                    .should().dependOnClassesThat().resideInAnyPackage(
                            "jakarta.servlet..", "javax.servlet..", "java.sql..", "javax.sql..", "org.h2..",
                            "jakarta.mail..", "freemarker..", "jakarta.persistence..", "org.hibernate..", "org.flywaydb..")
                    .because("the domain must not know how it is delivered (HTTP) or stored (JPA/JDBC); "
                            + "only the standard jakarta.transaction.Transactional annotation is allowed");

    @ArchTest
    static final ArchRule controllers_reside_only_in_web =
            classes().that().areAssignableTo(HttpServlet.class)
                    .or().haveSimpleNameEndingWith("Controller")
                    .or().areAnnotatedWith(Controller.class)
                    .or().areAnnotatedWith(RestController.class)
                    .should().resideInAPackage(WEB);

    @ArchTest
    static final ArchRule repositories_reside_only_in_persistence =
            classes().that().haveSimpleNameEndingWith("Repository")
                    .or().haveSimpleNameEndingWith("Dao")
                    .or().areAnnotatedWith(Repository.class)
                    .or().implement(CatalogRepositoryPort.class)
                    .or().implement(CommentRepositoryPort.class)
                    .or().implement(UserRepositoryPort.class)
                    .should().resideInAPackage(PERSISTENCE);

    /** Лаб 4: домен не знає про Spring — його класи стають бінами лише через @Bean у web-конфігурації. */
    @ArchTest
    static final ArchRule core_does_not_depend_on_spring =
            noClasses().that().resideInAPackage(CORE)
                    .should().dependOnClassesThat().resideInAPackage("org.springframework..")
                    .because("core services are registered as beans via @Bean in DomainConfig");

    /** Лаб 4: класи-конфігурації Spring лише у web (композиційний корінь застосунку). */
    @ArchTest
    static final ArchRule configurations_reside_only_in_web =
            classes().that().areAnnotatedWith(Configuration.class)
                    .should().resideInAPackage(WEB);

    /** Лаб 8: після переходу на JPA ручний JDBC не використовується в жодному модулі. */
    @ArchTest
    static final ArchRule no_jdbc_anywhere =
            noClasses().should().dependOnClassesThat().resideInAnyPackage(
                            "java.sql..", "javax.sql..", "org.h2..", "org.springframework.jdbc..")
                    .because("data access goes through JPA repositories only");

    /** Лаб 8: JPA, Hibernate і Spring Data — лише в persistence (сутності не виходять за межі модуля). */
    @ArchTest
    static final ArchRule jpa_is_used_only_in_persistence =
            noClasses().that().resideOutsideOfPackage(PERSISTENCE)
                    .should().dependOnClassesThat().resideInAnyPackage(
                            "jakarta.persistence..", "org.hibernate..", "org.springframework.data..");

    /** Лаб 8: сутності — тільки в пакеті persistence.entity. */
    @ArchTest
    static final ArchRule entities_reside_in_persistence_entity =
            classes().that().areAnnotatedWith(jakarta.persistence.Entity.class)
                    .should().resideInAPackage("ua.sumdu.bookcatalog.persistence.entity");

    @ArchTest
    static final ArchRule layers_are_respected =
            layeredArchitecture().consideringOnlyDependenciesInLayers()
                    .layer("Core").definedBy(CORE)
                    .layer("Persistence").definedBy(PERSISTENCE)
                    .layer("Web").definedBy(WEB)
                    .whereLayer("Web").mayNotBeAccessedByAnyLayer()
                    .whereLayer("Persistence").mayNotBeAccessedByAnyLayer()
                    .whereLayer("Core").mayOnlyBeAccessedByLayers("Persistence", "Web");

    /** Правило з контрольного питання 4: усі класи core мають лише публічні конструктори. */
    @ArchTest
    static final ArchRule core_classes_have_public_constructors =
            constructors().that().areDeclaredInClassesThat().resideInAPackage(CORE)
                    .and().areDeclaredInClassesThat().areNotEnums()
                    .should().bePublic();

    /** Лаб 9: Spring Security — лише у web; core перевіряє права через Actor і стандартну @RolesAllowed. */
    @ArchTest
    static final ArchRule spring_security_is_used_only_in_web =
            noClasses().that().resideOutsideOfPackage(WEB)
                    .should().dependOnClassesThat().resideInAPackage("org.springframework.security..")
                    .because("authentication is a delivery concern; the domain sees only Actor and roles");

    /** Лаб 10: аспекти — лише в пакеті web.aop; домен не знає про AOP. */
    @ArchTest
    static final ArchRule aspects_reside_in_web_aop =
            classes().that().areAnnotatedWith(org.aspectj.lang.annotation.Aspect.class)
                    .should().resideInAPackage("ua.sumdu.bookcatalog.web.aop");

    @ArchTest
    static final ArchRule core_does_not_depend_on_aspectj =
            noClasses().that().resideInAPackage(CORE)
                    .should().dependOnClassesThat().resideInAPackage("org.aspectj..");
}
