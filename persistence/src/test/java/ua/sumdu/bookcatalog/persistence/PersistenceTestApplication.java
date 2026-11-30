package ua.sumdu.bookcatalog.persistence;

import org.springframework.boot.SpringBootConfiguration;
import org.springframework.boot.autoconfigure.AutoConfigurationPackage;

/** Мінімальна конфігурація для @DataJpaTest: сутності й репозиторії шукаються в пакеті persistence. */
@SpringBootConfiguration
@AutoConfigurationPackage
class PersistenceTestApplication {
}
