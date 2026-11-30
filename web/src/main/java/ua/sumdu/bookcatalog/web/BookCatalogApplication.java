package ua.sumdu.bookcatalog.web;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.AutoConfigurationPackage;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.ConfigurationPropertiesScan;

/**
 * Точка входу Spring Boot.
 * {@code @SpringBootApplication} = {@code @Configuration} + {@code @EnableAutoConfiguration} + {@code @ComponentScan}.
 * Пакет сканування розширено до ua.sumdu.bookcatalog, щоб контейнер знайшов біни модуля persistence
 * (@Repository, @Component) без імпорту їхніх класів у web.
 * Лаб 8: {@code @AutoConfigurationPackage} розширює і пакет автоконфігурації — за ним Spring Boot
 * шукає JPA-сутності (@Entity) та інтерфейси Spring Data (JpaRepository) у модулі persistence.
 */
@SpringBootApplication(scanBasePackages = "ua.sumdu.bookcatalog")
@AutoConfigurationPackage(basePackages = "ua.sumdu.bookcatalog")   // Лаб 8: @Entity і JpaRepository з модуля persistence
@ConfigurationPropertiesScan
public class BookCatalogApplication {

    public static void main(String[] args) {
        SpringApplication.run(BookCatalogApplication.class, args);
    }
}
