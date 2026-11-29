package ua.sumdu.bookcatalog.web;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.ConfigurationPropertiesScan;

/**
 * Точка входу Spring Boot.
 * {@code @SpringBootApplication} = {@code @Configuration} + {@code @EnableAutoConfiguration} + {@code @ComponentScan}.
 * Пакет сканування розширено до ua.sumdu.bookcatalog, щоб контейнер знайшов біни модуля persistence
 * (@Repository, @Component) без імпорту їхніх класів у web.
 */
@SpringBootApplication(scanBasePackages = "ua.sumdu.bookcatalog")
@ConfigurationPropertiesScan
public class BookCatalogApplication {

    public static void main(String[] args) {
        SpringApplication.run(BookCatalogApplication.class, args);
    }
}
