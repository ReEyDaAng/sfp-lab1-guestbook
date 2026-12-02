-- Комплексна лаба: демонстраційні дані для PostgreSQL (Render).
-- Ті самі книги, автори відгуків і відгуки, що й у db/seed/h2/V2__seed_data.sql,
-- але з інтервалами PostgreSQL замість DATEADD (H2).
-- Облікових записів із паролями тут немає: адміністратора створює застосунок під час старту
-- зі змінних середовища APP_ADMIN_* (AdminAccountInitializer), читачі реєструються через /register.

INSERT INTO books (title, author, published_year) VALUES
    ('Кобзар', 'Тарас Шевченко', 1840),
    ('Лісова пісня', 'Леся Українка', 1911),
    ('Тіні забутих предків', 'Михайло Коцюбинський', 1911),
    ('Захар Беркут', 'Іван Франко', 1883),
    ('Чорна рада', 'Пантелеймон Куліш', 1857),
    ('Земля', 'Ольга Кобилянська', 1902),
    ('Місто', 'Валер''ян Підмогильний', 1928),
    ('Тигролови', 'Іван Багряний', 1944),
    ('Сад Гетсиманський', 'Іван Багряний', 1950),
    ('Маруся Чурай', 'Ліна Костенко', 1979),
    ('Design Patterns', 'Erich Gamma et al.', 1994),
    ('Refactoring', 'Martin Fowler', 1999),
    ('Patterns of Enterprise Application Architecture', 'Martin Fowler', 2002),
    ('Domain-Driven Design', 'Eric Evans', 2003),
    ('Java Concurrency in Practice', 'Brian Goetz', 2006),
    ('Clean Code', 'Robert C. Martin', 2008),
    ('Clean Architecture', 'Robert C. Martin', 2017),
    ('Effective Java', 'Joshua Bloch', 2018);

-- Автори відгуків без пароля: увійти під ними не можна (лаб 9)
INSERT INTO users (username, role) VALUES
    ('Бібліотекар', 'ADMIN'),
    ('Олена', 'USER'),
    ('Андрій', 'USER'),
    ('Марія', 'USER');

INSERT INTO comments (book_id, user_id, text, created_at) VALUES
    ((SELECT id FROM books WHERE title = 'Кобзар'), (SELECT id FROM users WHERE username = 'Бібліотекар'),
     'Перший відгук у каталозі: додано під час створення бази.', NOW() - INTERVAL '3 days'),
    ((SELECT id FROM books WHERE title = 'Кобзар'), (SELECT id FROM users WHERE username = 'Олена'),
     'Перечитую щороку — «Сон» і «Кавказ» звучать сьогодні як ніколи.', NOW() - INTERVAL '2 days'),
    ((SELECT id FROM books WHERE title = 'Лісова пісня'), (SELECT id FROM users WHERE username = 'Марія'),
     'Найкраща драма-феєрія в українській літературі.', NOW() - INTERVAL '30 hours'),
    ((SELECT id FROM books WHERE title = 'Маруся Чурай'), (SELECT id FROM users WHERE username = 'Олена'),
     'Роман у віршах, який читається на одному диханні.', NOW() - INTERVAL '20 hours'),
    ((SELECT id FROM books WHERE title = 'Refactoring'), (SELECT id FROM users WHERE username = 'Андрій'),
     'Каталог рефакторингів — настільна книга для code review.', NOW() - INTERVAL '12 hours'),
    ((SELECT id FROM books WHERE title = 'Clean Code'), (SELECT id FROM users WHERE username = 'Андрій'),
     'Корисно, але деякі поради варто сприймати критично.', NOW() - INTERVAL '6 hours'),
    ((SELECT id FROM books WHERE title = 'Effective Java'), (SELECT id FROM users WHERE username = 'Олена'),
     'Must-read для кожного Java-розробника; розділ про record-и — у третьому виданні.', NOW() - INTERVAL '2 hours');
