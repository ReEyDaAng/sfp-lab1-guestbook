# Каталог книг: Spring Boot + Spring Security + Spring Data JPA + Flyway + AOP (Maven multi-module core / persistence / web, H2)

Дисципліна «Сучасні фреймворки програмування».
Гілки: `lab2` — Servlet API, `lab3-javalin` — Javalin, `lab4-spring` — Spring Core & Boot, `lab5-mvc` — Spring MVC, `lab6-thymeleaf` — Thymeleaf, `lab7-freemarker` — FreeMarker + e-mail, `lab8-jpa` — JPA, Hibernate, Flyway, `lab9-security` — Spring Security, `lab10-aop` — винятки, AOP, тестування, **`deploy` — розгортання на Render (Docker + PostgreSQL)** (ця гілка).
Каталог книг із відгуками, пошуком, пагінацією та видаленням відгуку за бізнес-правилом.
Архітектурні правила перевіряються ArchUnit-тестами.

## Комплексна лабораторна: розгортання на Render

| Що | Де |
|---|---|
| Код | GitHub, гілка `deploy` |
| Застосунок | Render Web Service (Docker, `web/Dockerfile`, контекст — корінь репозиторію) |
| БД | Render PostgreSQL (Managed), Flyway: `db/migration` + `db/seed/{vendor}` |
| CI | GitHub Actions: `.github/workflows/ci.yml` (тести, JAR, smoke-тест на PostgreSQL), `health-check.yml` |
| Інфраструктура як код | `render.yaml` (Blueprint: БД + веб-сервіс) |

Профіль `prod` (`application-prod.yaml`, вмикається в Dockerfile): PostgreSQL зі змінних середовища, `ddl-auto=validate`,
без SQL у журналі, порт `${PORT}`, Actuator лише `health` і `info`, H2 Console вимкнено.

Змінні середовища Web Service:

| Змінна | Значення |
|---|---|
| `SPRING_DATASOURCE_URL` | Internal Database URL з Render (`postgresql://…` перетворюється на JDBC автоматично) або `jdbc:postgresql://host:5432/db` |
| `SPRING_DATASOURCE_USERNAME`, `SPRING_DATASOURCE_PASSWORD` | потрібні, лише якщо URL у форматі JDBC без логіна |
| `APP_ADMIN_PASSWORD` (`APP_ADMIN_USERNAME`, `APP_ADMIN_EMAIL`) | адміністратор, якого застосунок створює під час першого старту |
| `APP_BASE_URL` | публічна адреса сервісу |
| `MAIL_USERNAME`, `MAIL_PASSWORD`, `APP_MAIL_ADMIN`, `APP_EMAIL_CONFIRMATION` | необов'язково: Gmail SMTP і підтвердження e-mail |

Локальна перевірка продакшн-образу:

```powershell
docker compose up --build      # http://localhost:8080, адміністратор admin / Local_Admin_2026
```

## Лабораторна № 10: винятки, AOP, тестування

- `CommentService.delete(bookId, commentId, createdAt, actor)` (core): ідентифікатори > 0, `createdAt` обов'язковий і збігається зі збереженим, правило 24 год, книга існує, права автора; лише потім порт `CommentRepositoryPort.delete(bookId, commentId)`.
- Власні винятки core: `InvalidCommentDeleteException` (400), `CommentTooOldException` (400), `BookNotFoundException` (404), `InappropriateCommentException` (400, заборонені слова `catalog.comments.banned-words`).
- `web/.../api/GlobalApiExceptionHandler` (`@RestControllerAdvice`): ці винятки → `{"error": "..."}` + журнал SLF4J.
- `POST /comments/delete` (`CommentsController`, HTTP Basic): параметри `bookId`, `commentId`, `createdAt` (ISO-8601).
- `ServiceConfig` (раніше `DomainConfig`) реєструє сервіси core як біни.
- AOP (`web/.../aop`): `CommentServiceLoggingAspect` — параметри, час і помилки `CommentService.delete(..)`; `ServiceTimingAspect` — час усіх методів `core.service..*`.
- HTML: порушення бізнес-правила → `UiExceptionHandler` → redirect `/oops` з повідомленням.
- Тести: `CommentServiceTest` (JUnit 5 + Mockito, core), `CommentDeleteExceptionIT` (`@SpringBootTest` + MockMvc + `@MockitoBean`), `CommentDeleteFlowTest` (реальний сервіс, журнали аспектів).

```powershell
curl.exe -i -u reader:Reader_2026 -X POST http://localhost:8081/comments/delete -d bookId=1 -d commentId=1 -d createdAt=2026-11-27T21:16:00Z
```

## Лабораторна № 9: Spring Security

Демо-акаунти для локальної H2 (міграція `db/seed/h2/V4__seed_accounts.sql`, паролі зберігаються як BCrypt-хеші; на PostgreSQL/Render їх немає):

| Логін | Пароль | Роль |
|---|---|---|
| `admin` | `Admin_2026` | ADMIN — повний доступ: додавання, редагування, видалення книг; H2 Console; модерація відгуків |
| `reader` | `Reader_2026` | USER — перегляд каталогу й відгуків, власні відгуки |

| Маршрут | Гість | USER | ADMIN |
|---|---|---|---|
| `/login`, `/register`, `/confirm`, `/css/**`, `/js/**`, `/images/**` | так | так | так |
| `GET /books/**`, `GET /users/**` | → `/login` | так | так |
| `POST /books/{id}/comments`, видалення власного відгуку | → `/login` | так | так |
| `/books/add`, `/books/{id}/edit`, `/books/{id}/delete`, `/h2-console` | → `/login` | 403 | так |
| `GET /api/**` (HTTP Basic) | 401 | так | так |
| `POST/PUT/DELETE /api/**` (крім відгуків) | 401 | 403 | так |

- `web/.../security/SecurityConfig` — два `SecurityFilterChain`: `/api/**` + `/actuator/**` (HTTP Basic, stateless, JSON 401/403) і сторінки (форма `/login`, CSRF, logout → `/login?logout`, відмова → `/403`).
- `DatabaseUserDetailsService` — власний `UserDetailsService`: `UserService` (core) → `UserRepositoryPort` → JPA.
- Реєстрація `/register`: роль USER, пароль → `BCryptPasswordEncoder` (порт `PasswordHasher` у core); підтвердження e-mail `/confirm?code=…` (`catalog.security.require-email-confirmation`). Без SMTP посилання пишеться в журнал; у профілі `local-mail` лист видно на `/dev/mailbox`.
- Метод-рівнева безпека: `@RolesAllowed("ADMIN")` (JSR-250) на `CatalogService.addBook/updateBook/deleteBook` + `@EnableMethodSecurity(jsr250Enabled = true)`.
- Права на відгук перевіряє core (`Actor`): автор — протягом 24 год, ADMIN — завжди, інші — 403.
- Аудит: журнал `security.audit` — `LOGIN_SUCCESS`, `LOGIN_FAILURE`, `LOGOUT`, `ACCESS_DENIED`, `REGISTER`, `EMAIL_CONFIRMED`.

```powershell
curl.exe -i http://localhost:8081/api/books                       # 401 Unauthorized
curl.exe -u reader:Reader_2026 http://localhost:8081/api/books     # 200
curl.exe -i -u reader:Reader_2026 -X DELETE http://localhost:8081/api/books/5   # 403 Forbidden
```

## Лабораторна № 8: JPA, Hibernate, Flyway

Ручний JDBC (`JdbcCatalogRepository`, `JdbcCommentRepository`, `SchemaInitializer`) замінено на ORM.

| Що | Де |
|---|---|
| Сутності `BookEntity`, `UserEntity`, `CommentEntity` | `persistence/.../persistence/entity` |
| Зв'язки | `BookEntity 1 ── * CommentEntity * ── 1 UserEntity`: `@OneToMany(mappedBy, cascade = ALL, orphanRemoval, LAZY)` ↔ `@ManyToOne(LAZY)` |
| Spring Data | `BookRepository`, `UserRepository`, `CommentRepository extends JpaRepository` (`findByUserId` з `JOIN FETCH`) |
| Адаптери портів core | `JpaCatalogRepository`, `JpaCommentRepository`, `JpaUserRepository` (`@Repository`, `@Transactional`) |
| Міграції Flyway | `db/migration/V1__init.sql` (books, users, comments, FK, індекси), `db/seed/{h2,postgresql}/V2__seed_data.sql` (демо-дані) |
| Сторінка відгуків користувача | `GET /users/{id}/comments` → `UsersPageController` → `templates/user-comments.html` |
| Видалення книги з каскадом | `DELETE /api/books/{id}` → `CatalogService.deleteBook` → відгуки видаляються разом із книгою |

- `core` лишається без Spring і JPA: транзакції позначено стандартною анотацією `@jakarta.transaction.Transactional`,
  Spring застосовує її до бінів `CatalogService` і `CommentService` (транзакційний проксі).
- Автор відгуку — користувач: якщо імені ще немає в `users`, `CommentService.add` створює користувача з роллю `USER`.
- `spring.jpa.hibernate.ddl-auto=validate`: схему створює лише Flyway, Hibernate перевіряє її відповідність сутностям.
- `spring.jpa.open-in-view=false`, `show-sql=true` + `format_sql` — SQL Hibernate видно в консолі.
- H2 Console: `http://localhost:8081/h2-console`, JDBC URL `jdbc:h2:file:./data/catalog-jpa;AUTO_SERVER=TRUE`, користувач `sa`, пароль порожній.

```powershell
mvn clean install
java -jar web\target\bookcatalog.jar     # БД створюється в .\data\catalog-jpa.mv.db
```

## Лабораторна № 7: FreeMarker і e-mail

Після додавання книги через форму `/books/add` застосунок надсилає HTML-лист «Нова книга в каталозі».
Сторінки лишаються на Thymeleaf, FreeMarker використовується лише для листів.

| Файл | Призначення |
|---|---|
| `templates/email/new_book.ftl` | лист: `${title}`, `${author}`, `${year}`, `${added}`, блок «Раритетне видання» для книг до 2000 р. |
| `templates/email/layout/header.ftl`, `footer.ftl` | спільна шапка з логотипом (raw-URL GitHub) і футер «BookApp © рік» |
| `static/img/logo.png` | логотип застосунку |
| `web/.../mail/EmailFreemarkerConfig` | окрема `freemarker.template.Configuration` для листів (HTML-екранування, UTF-8) |
| `web/.../mail/EmailTemplateProcessor` | рендеринг шаблону в HTML |
| `web/.../mail/MailService` | модель листа + `MimeMessageHelper` + `JavaMailSender` |

### Відправка через Gmail

Облікових даних у репозиторії немає — їх читає `application.yaml` зі змінних середовища.
Потрібен App Password (Google Account → Security → 2-Step Verification → App passwords).

```powershell
$env:MAIL_USERNAME = "you@gmail.com"
$env:MAIL_PASSWORD = "xxxx xxxx xxxx xxxx"   # 16-символьний App Password
$env:MAIL_TO = "you@gmail.com"                # кому надсилати (за замовчуванням = MAIL_USERNAME)
mvn -pl web -am spring-boot:run
```

Без цих змінних книга додається, а в журналі з'являється попередження, що пошту не налаштовано.

### Перевірка без Gmail (профіль `local-mail`)

```powershell
mvn -pl web -am spring-boot:run "-Dspring-boot.run.profiles=local-mail"
```

Вбудований SMTP-сервер GreenMail слухає `localhost:3025`; отримані листи — на http://localhost:8081/dev/mailbox.

```bash
mvn test   # 61 тест; листи перевіряються на GreenMail (MailNotificationTest, MailFailureTest, EmailTemplateProcessorTest)
```

## Лабораторна № 6: Thymeleaf

Серверний рендеринг HTML: `ui/BooksPageController` кладе дані в `Model` і повертає ім'я шаблону.

| Адреса | Шаблон | Що показує |
|---|---|---|
| `GET /books?q=&page=&sort=` | `books.html` | список (`th:each`), пошук, сторінки, «Немає книг» (`th:if`/`th:unless`) |
| `GET /books/add`, `POST /books/add` | `book-form.html` | форма `th:object="${book}"` + `th:field`, помилки валідації, PRG + flash |
| `GET /books/{id}`, `POST /books/{id}/comments` | `book.html` | книга, відгуки, форма відгуку, видалення протягом 24 год |
| помилки сторінок / невідомі адреси | `error.html` | статус і локалізоване повідомлення |

- Фрагменти: `templates/fragments/header.html` (`head(title)`, `header`, `flash`, `footer`), підключення `th:replace="~{fragments/header :: header}"`.
- i18n: `messages.properties` (українська, за замовчуванням) і `messages_en.properties`; у шаблонах `#{ключ}`.
  Мова — із заголовка `Accept-Language` (налаштування браузера); непідтримувана мова → українська.
  Тексти помилок валідації — за кодами `NotBlank.book.title`, `typeMismatch.book.year` тощо.
- `core`/`persistence`: додано лише операцію додавання книги (`CatalogService.addBook`, `CatalogRepositoryPort.add`), потрібну для форми.
- REST API лаб 2–5 перенесено під `/api` (`/api/books`, `/api/comments`), щоб адреси `/books…` віддавали HTML.

```bash
mvn -pl web -am spring-boot:run   # http://localhost:8081/books
mvn test                          # 55 тестів (core 18, persistence 5, web 32 — з них 9 для сторінок Thymeleaf)
```

## Лабораторна № 5: Spring MVC

- `web/.../config/WebConfig.java` — `@Configuration @EnableWebMvc implements WebMvcConfigurer`: перехоплювач журналу,
  статичні ресурси, `GET /` → `index.html`, view resolver для `forward:`, ObjectMapper Spring Boot у Jackson-конвертері.
  `@EnableWebMvc` вимикає `WebMvcAutoConfiguration`, тому ці налаштування задано явно; `DispatcherServlet`
  і далі реєструє `DispatcherServletAutoConfiguration` (`spring.mvc.servlet.load-on-startup: 1`).
- Контролери замість сервлетів: `BooksController` (JSON API книг, замість BooksApiServlet), `BookPageController`
  (HTML-сторінка книги, замість BooksServlet), `CommentsController` (CRUD відгуків, замість CommentsServlet).
- `core`: перевірка ідентифікаторів (`ValidationException.requirePositiveId`) і CRUD відгуків у `CommentService`
  (`add`, `get`, `listForBook`, `editText`, `delete`); редагувати й видаляти можна лише протягом `catalog.comments.delete-window`.
- `persistence`: `JpaCommentRepository.updateText` (зміна поля керованої сутності → `UPDATE` під час commit).
- `GET /api/mvc` — реєстрація `DispatcherServlet`, режим `@EnableWebMvc`, таблиця маршрутів.

| Метод | Шлях | Відповідь |
|---|---|---|
| GET | `/books?q=&page=&size=&sort=` | 200, сторінка книг (JSON) |
| GET | `/books/{id}` | 200, книга з коментарями (JSON) або HTML для `Accept: text/html` |
| POST | `/comments` `{bookId, author, text}` | 201 + `Location: /comments/{id}` |
| GET | `/comments/{id}`, `/comments?bookId=` | 200 |
| PUT | `/comments/{id}` `{text}` | 200; 409 після закінчення вікна |
| DELETE | `/comments/{id}` | 204; 409 після закінчення вікна |

```bash
mvn test        # 42 тести: core 15, persistence 4, ArchUnit 9, web (контекст 4, книги 5, відгуки 2, MVC-конфігурація 3)
```

## Лабораторна № 4: Spring Core & Boot

```bash
mvn -pl web -am spring-boot:run        # http://localhost:8081/  (порт — з application.yaml)
mvn package -DskipTests && java -jar web/target/bookcatalog.jar --server.port=9090 --catalog.default-page-size=3
mvn test                               # 34 тести: core 12, persistence 4, ArchUnit 9, контекст Spring 4, MockMvc 5
```

| Що | Де |
|---|---|
| `@SpringBootApplication`, `main()` | `web/.../BookCatalogApplication.java` (сканування `ua.sumdu.bookcatalog`) |
| `@Configuration` + `@Bean` (`Clock`, `CatalogService`, `CommentService`) | `web/.../config/ServiceConfig.java` |
| `@ConfigurationProperties("catalog")` | `web/.../config/CatalogProperties.java` |
| `@RestController`, `@Controller`, `@RestControllerAdvice` | `web/.../api/*` |
| `@Service` (перелік бінів), `@Component` (фільтр журналу) | `web/.../support/*` |
| `@Repository` (JDBC-адаптери), `@Component` + `@PostConstruct/@PreDestroy` | `persistence/...` |
| Конфігурація | `web/src/main/resources/application.yaml` |

- **DI через конструктор** — контролери, репозиторії, `@Bean`-методи; **через поле** — `AboutController` (`@Autowired`, `@Value`).
- `core` не залежить від Spring (ArchUnit): доменні сервіси стають бінами через `@Bean` у `DomainConfig`.
- `web` не імпортує `persistence`: `@Repository`-біни знаходить сканування компонентів, модуль підключено зі scope `runtime`.
- Автоконфігурація: Tomcat, Spring MVC, Jackson, DataSource (HikariCP) з `spring.datasource.*`, JPA/Hibernate, Flyway, Actuator.
- `GET /api/about` — параметри застосунку і власні біни з їхніми залежностями; `GET /actuator/health`, `POST /actuator/shutdown`.

## Модулі та напрямки залежностей

```
            ┌──────────────┐
            │     core     │  моделі, Page/PageRequest, порти, сервіси, бізнес-правила
            └──────▲───▲───┘  (JDK + jakarta.transaction-api: без Servlet API, JDBC, JPA)
       compile     │   │     compile
   ┌───────────────┘   └───────────────┐
┌──┴───────────┐                ┌──────┴───────┐
│ persistence  │   runtime      │     web      │  Spring Boot: контролери, конфігурація, UI
│ JPA → H2     │◄ ─ ─ ─ ─ ─ ─ ─ ┤  (jar)       │
└──────────────┘(component scan)└──────────────┘
```

- `core` (jar): `Book`, `Comment`, `User`, `CommentWithBook`, `BookDetails`, `Page`, `PageRequest`, `SortField`, порти `CatalogRepositoryPort`, `CommentRepositoryPort`, `UserRepositoryPort`, сервіси `CatalogService`, `CommentService`, `UserService`, доменні винятки.
- `persistence` (jar): JPA-сутності, інтерфейси Spring Data, `@Repository`-адаптери `Jpa*Repository`, міграції Flyway; `EntityManagerFactory`, `DataSource` і Flyway налаштовує автоконфігурація.
- `web` (jar, Spring Boot): `BookCatalogApplication`, `config/` (`ServiceConfig`, `CatalogProperties`), `api/` (контролери, обробник помилок), `support/`, статичні сторінки в `resources/static`.

`web` залежить від `persistence` лише зі scope `runtime`: модуль потрапляє у виконуваний JAR, але під час компіляції класи `persistence` для `web` недоступні.

## Версії

JDK 24.0.2 (компіляція з `--release 21`), Maven 3.9.9, Spring Boot 3.4.1 (Spring Framework 6.2, Tomcat 10.1), Spring Data JPA 3.4.1, Hibernate ORM 6.6.4, Flyway 10.20.1, H2 2.3.232, HikariCP, Jackson 2.18, Logback 1.5, JUnit 5.11, ArchUnit 1.3.0.

## Збірка, тести, запуск

Див. команди вище. База: `spring.datasource.url` у `application.yaml` (`jdbc:h2:file:./data/catalog-jpa;AUTO_SERVER=TRUE`,
відносно робочого каталогу: для `spring-boot:run` це `web/`). Будь-який параметр можна перевизначити `--ключ=значення` або змінною середовища.

## HTTP API

| Метод | Шлях | Успіх | Помилки |
|---|---|---|---|
| GET | `/books?q=&page=&size=&sort=` | 200, сторінка книг | 400 (page < 1, size ∉ 1..50, невідоме поле sort, q > 100) |
| GET | `/books/{id}` | 200: JSON (книга + відгуки) або HTML-сторінка, якщо `Accept: text/html` | 400 (id не число), 404 |
| POST | `/books/{id}/comments` (JSON `{author, text}`) | 201 + `Location` | 400 (валідація, зламаний JSON), 404, 415 |
| DELETE | `/books/{id}/comments/{commentId}` | 204 | 404, **409 (минуло ≥ 24 год)** |

`sort`: `title`, `author` або `year`, опційно `,asc` / `,desc` (наприклад `year,desc`). `page` рахується з 1, `size` за замовчуванням 10.
Будь-яка 5xx-помилка (збій БД тощо) повертає 500. Непідтримуваний метод отримує 405, невідомий шлях — 404.

Усі помилки мають однаковий JSON-формат (`@RestControllerAdvice GlobalApiExceptionHandler`):

```json
{"timestamp":"2026-11-29T18:41:09Z","status":409,"error":"Conflict",
 "message":"Comment 1 can be deleted only within 24 hours after creation","path":"/books/1/comments/1"}
```

## Логування

- `INFO`: `Comment created: id=…, bookId=…, author='…', length=…` і `Comment deleted: id=…, bookId=…, author='…', ageMinutes=…`;
- `WARN`: кожна відповідь 4xx (`GET /books?page=0 -> 400 …`);
- `ERROR`: кожна відповідь 5xx разом зі стеком (коренева причина першою).

## Архітектурні правила (ArchUnit, `web/src/test/.../ArchitectureTest.java`)

1. `web` не залежить від `persistence`.
2. `core` не залежить від Servlet API, `java.sql`, `javax.sql`, H2, JPA, Hibernate, Flyway.
3. Контролери (`HttpServlet`, `*Controller`, `@Controller`, `@RestController`) — лише у `web`.
4. Репозиторії/DAO (`*Repository`, `*Dao`, `@Repository`, реалізації портів) — лише у `persistence`.
5. JDBC (`java.sql`, `javax.sql`, `org.h2`, `spring-jdbc`) не використовується в жодному модулі (лаб 8).
6. Шари: `web` і `persistence` ніхто не використовує, `core` — лише `web` і `persistence`.
7. Усі конструктори класів `core` (крім enum) публічні.
8. `core` не залежить від Spring (`org.springframework..`).
9. Класи `@Configuration` — лише у `web`.
10. JPA, Hibernate і Spring Data — лише в `persistence`; `@Entity` — лише в пакеті `persistence.entity`.
11. Spring Security — лише у `web` (лаб 9).
12. Аспекти (`@Aspect`) — лише у `web.aop`; `core` не залежить від AspectJ (лаб 10).
