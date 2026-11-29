# Книга відгуків (Maven + Jetty 11 + JDBC/H2)

Лабораторна робота № 1 з дисципліни «Сучасні фреймворки програмування».
Односторінковий веб-додаток Jakarta Servlet: форма відгуку та список відгуків, збереження в H2 через JDBC.

## Версії

| Компонент | Версія |
|---|---|
| JDK | 24.0.2 (код компілюється з `--release 21`) |
| Maven | 3.9.9 |
| Jetty (`jetty-maven-plugin`) | 11.0.24 |
| Jakarta Servlet API | 5.0.0 (`provided`) |
| H2 | 2.3.232 |
| Jackson Databind | 2.18.2 |
| SLF4J / Logback | 2.0.16 / 1.5.12 |

## Запуск

```bash
mvn jetty:run
```

Після рядка `Started Server` відкрити <http://localhost:8080/> (contextPath = `/`).
Зупинка: `Ctrl+C`. Зібрати WAR без запуску: `mvn package` → `target/guestbook.war`.

## База даних

- JDBC URL: `jdbc:h2:file:./data/guest;AUTO_SERVER=TRUE`
- Файл: `./data/guest.mv.db` відносно каталогу, з якого запущено `mvn` (тобто `guestbook/data/guest.mv.db`).
- Таблиця створюється автоматично під час старту (`AppInit`):

```sql
CREATE TABLE IF NOT EXISTS comments (
    id         BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    author     VARCHAR(64)   NOT NULL,
    text       VARCHAR(1000) NOT NULL,
    created_at TIMESTAMP     DEFAULT CURRENT_TIMESTAMP NOT NULL
)
```

## Ендпоїнти

| Метод | Шлях | Опис | Відповідь |
|---|---|---|---|
| GET | `/` | HTML-сторінка з формою і списком відгуків | 200 |
| GET | `/comments` | JSON-масив відгуків, останні зверху | 200; 500 — збій БД |
| POST | `/comments` | Додати відгук; поля форми `author` (обов'язково, ≤ 64), `text` (обов'язково, ≤ 1000) | 204 без тіла; 400 — помилка валідації; 500 — збій БД |

Приклад:

```bash
curl -i -X POST -d "author=Student&text=Hello" http://localhost:8080/comments   # 204
curl -i http://localhost:8080/comments                                          # 200 + JSON
```

Тіло помилки 400/500: `{"error": "..."}`.
Після успішного додавання в консоль пишеться INFO-лог:

```
20:09:57.897 INFO  [qtp...] u.s.g.CommentsServlet - New comment: id=1, author='Олена Коваль', length=106
```

## Структура

```
guestbook/
├── pom.xml                              packaging=war, compiler release 21, jetty-maven-plugin 11
└── src/main/
    ├── java/ua/sumdu/guestbook/
    │   ├── AppInit.java                 @WebListener: створює таблицю під час старту
    │   ├── Db.java                      JDBC URL і отримання з'єднання
    │   ├── Comment.java                 record-модель відгуку
    │   ├── CommentDao.java              SQL-запити (SELECT / INSERT)
    │   └── CommentsServlet.java         @WebServlet("/comments"): doGet / doPost, валідація, коди
    ├── resources/logback.xml            формат і рівні логування
    └── webapp/
        ├── index.html                   сторінка з формою (fetch до /comments)
        └── WEB-INF/web.xml              дескриптор розгортання (welcome-file)
```
