# Каталог книг: Spring MVC + Thymeleaf + e-mail на FreeMarker (Spring Boot) (Maven multi-module core / persistence / web + JDBC/H2)

Дисципліна «Сучасні фреймворки програмування».
Гілки: `lab2` — Servlet API, `lab3-javalin` — Javalin, `lab4-spring` — Spring Core & Boot, `lab5-mvc` — Spring MVC, `lab6-thymeleaf` — Thymeleaf, **`lab7-freemarker` — FreeMarker + e-mail** (ця гілка).
Каталог книг із відгуками, пошуком, пагінацією та видаленням відгуку за бізнес-правилом.
Архітектурні правила перевіряються ArchUnit-тестами.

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
- `persistence`: `JdbcCommentRepository.updateText` (SQL `UPDATE`).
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
| `@Configuration` + `@Bean` (`Clock`, `CatalogService`, `CommentService`) | `web/.../config/DomainConfig.java` |
| `@ConfigurationProperties("catalog")` | `web/.../config/CatalogProperties.java` |
| `@RestController`, `@Controller`, `@RestControllerAdvice` | `web/.../api/*` |
| `@Service` (перелік бінів), `@Component` (фільтр журналу) | `web/.../support/*` |
| `@Repository` (JDBC-адаптери), `@Component` + `@PostConstruct/@PreDestroy` | `persistence/...` |
| Конфігурація | `web/src/main/resources/application.yaml` |

- **DI через конструктор** — контролери, репозиторії, `SchemaInitializer`, `@Bean`-методи; **через поле** — `AboutController` (`@Autowired`, `@Value`).
- `core` не залежить від Spring (ArchUnit): доменні сервіси стають бінами через `@Bean` у `DomainConfig`.
- `web` не імпортує `persistence`: `@Repository`-біни знаходить сканування компонентів, модуль підключено зі scope `runtime`.
- Автоконфігурація: Tomcat, Spring MVC, Jackson, DataSource (HikariCP) з `spring.datasource.*`, Actuator.
- `GET /api/about` — параметри застосунку і власні біни з їхніми залежностями; `GET /actuator/health`, `POST /actuator/shutdown`.

## Модулі та напрямки залежностей

```
            ┌──────────────┐
            │     core     │  моделі, Page/PageRequest, порти, сервіси, бізнес-правила
            └──────▲───▲───┘  (лише JDK: без Servlet API, без JDBC)
       compile     │   │     compile
   ┌───────────────┘   └───────────────┐
┌──┴───────────┐                ┌──────┴───────┐
│ persistence  │   runtime      │     web      │  Spring Boot: контролери, конфігурація, UI
│ JDBC → H2    │◄ ─ ─ ─ ─ ─ ─ ─ ┤  (jar)       │
└──────────────┘(component scan)└──────────────┘
```

- `core` (jar): `Book`, `Comment`, `BookDetails`, `Page`, `PageRequest`, `SortField`, порти `CatalogRepositoryPort`, `CommentRepositoryPort`, сервіси `CatalogService`, `CommentService`, доменні винятки.
- `persistence` (jar): `@Repository JdbcCatalogRepository`, `@Repository JdbcCommentRepository`, `@Component SchemaInitializer`; `DataSource` надає автоконфігурація.
- `web` (jar, Spring Boot): `BookCatalogApplication`, `config/` (`DomainConfig`, `CatalogProperties`), `api/` (контролери, обробник помилок), `support/`, статичні сторінки в `resources/static`.

`web` залежить від `persistence` лише зі scope `runtime`: модуль потрапляє у виконуваний JAR, але під час компіляції класи `persistence` для `web` недоступні.

## Версії

JDK 24.0.2 (компіляція з `--release 21`), Maven 3.9.9, Spring Boot 3.4.1 (Spring Framework 6.2, Tomcat 10.1), H2 2.3.232, HikariCP, Jackson 2.18, Logback 1.5, JUnit 5.11, ArchUnit 1.3.0.

## Збірка, тести, запуск

Див. команди вище. База: `spring.datasource.url` у `application.yaml` (`jdbc:h2:file:./data/catalog;AUTO_SERVER=TRUE`,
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

Усі помилки мають однаковий JSON-формат (`@RestControllerAdvice ApiExceptionHandler`):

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
2. `core` не залежить від Servlet API, `java.sql`, `javax.sql`, H2.
3. Контролери (`HttpServlet`, `*Controller`, `@Controller`, `@RestController`) — лише у `web`.
4. Репозиторії/DAO (`*Repository`, `*Dao`, `@Repository`, реалізації портів) — лише у `persistence`.
5. JDBC використовується лише в `persistence`.
6. Шари: `web` і `persistence` ніхто не використовує, `core` — лише `web` і `persistence`.
7. Усі конструктори класів `core` (крім enum) публічні.
8. `core` не залежить від Spring (`org.springframework..`).
9. Класи `@Configuration` — лише у `web`.
