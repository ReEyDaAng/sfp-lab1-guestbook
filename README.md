# Каталог книг: 3-рівнева архітектура (Maven multi-module + Jetty 11 + JDBC/H2)

Лабораторна робота № 2 з дисципліни «Сучасні фреймворки програмування».
Каталог книг із відгуками, пошуком, пагінацією та видаленням відгуку за бізнес-правилом (лише протягом 24 годин).
Архітектурні правила перевіряються ArchUnit-тестами.

## Модулі та напрямки залежностей

```
            ┌──────────────┐
            │     core     │  моделі, Page/PageRequest, порти, сервіси, бізнес-правила
            └──────▲───▲───┘  (лише JDK: без Servlet API, без JDBC)
       compile     │   │     compile
   ┌───────────────┘   └───────────────┐
┌──┴───────────┐                ┌──────┴───────┐
│ persistence  │   runtime      │     web      │  контролер, JSON, коди помилок, логування, UI
│ JDBC → H2    │◄ ─ ─ ─ ─ ─ ─ ─ ┤  (war)       │
└──────────────┘ (ServiceLoader)└──────────────┘
```

- `core` (jar): `Book`, `Comment`, `BookDetails`, `Page`, `PageRequest`, `SortField`, порти `CatalogRepositoryPort`, `CommentRepositoryPort`, `RepositoryProvider`, сервіси `CatalogService`, `CommentService`, доменні винятки.
- `persistence` (jar): `JdbcCatalogRepository`, `JdbcCommentRepository`, `SchemaInitializer`, `JdbcRepositoryProvider` (зареєстрований у `META-INF/services`).
- `web` (war): `BooksController`, `JsonResponses`, `ApiError`, `AppInit` (композиційний корінь), статичні сторінки.

`web` залежить від `persistence` лише зі scope `runtime`: модуль потрапляє у `WEB-INF/lib`, але під час компіляції класи `persistence` для `web` недоступні.

## Версії

JDK 24.0.2 (компіляція з `--release 21`), Maven 3.9.9, Jetty 11.0.24, Servlet API 5.0, H2 2.3.232, Jackson 2.18.2, SLF4J 2.0.16 / Logback 1.5.12, JUnit 5.11.3, ArchUnit 1.3.0.

## Збірка, тести, запуск

```bash
mvn test                       # 22 тести: core (11), persistence (4), ArchUnit (7)
mvn jetty:run -pl web -am      # з кореня проєкту; далі http://localhost:8080/
```

База: `jdbc:h2:file:./data/catalog;AUTO_SERVER=TRUE` (файл `./data/catalog.mv.db` відносно каталогу запуску).
Інший URL можна задати властивістю `-Dbookcatalog.db.url=...`.

## HTTP API

| Метод | Шлях | Успіх | Помилки |
|---|---|---|---|
| GET | `/books?q=&page=&size=&sort=` | 200, сторінка книг | 400 (page < 1, size ∉ 1..50, невідоме поле sort, q > 100) |
| GET | `/books/{id}` | 200: JSON (книга + відгуки) або HTML-сторінка, якщо `Accept: text/html` | 400 (id не число), 404 |
| POST | `/books/{id}/comments` (JSON `{author, text}`) | 201 + `Location` | 400 (валідація, зламаний JSON), 404, 415 |
| DELETE | `/books/{id}/comments/{commentId}` | 204 | 404, **409 (минуло ≥ 24 год)** |

`sort`: `title`, `author` або `year`, опційно `,asc` / `,desc` (наприклад `year,desc`). `page` рахується з 1, `size` за замовчуванням 10.
Будь-яка 5xx-помилка (збій БД тощо) повертає 500. Непідтримуваний метод отримує 405, невідомий шлях — 404.

Усі помилки мають однаковий формат і `Content-Type: application/json;charset=UTF-8`:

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
3. Контролери (`HttpServlet`, `*Controller`, `*Servlet`) — лише у `web`.
4. Репозиторії/DAO (`*Repository`, `*Dao`, реалізації портів) — лише у `persistence`.
5. JDBC використовується лише в `persistence`.
6. Шари: `web` і `persistence` ніхто не використовує, `core` — лише `web` і `persistence`.
7. Усі конструктори класів `core` (крім enum) публічні.
