-- Лаб 9: демонстраційні облікові записи (лише для локальної розробки).
-- Паролі — BCrypt-хеші (cost 10): admin / Admin_2026, reader / Reader_2026.

INSERT INTO users (username, email, password, role, enabled) VALUES
    ('admin',  'admin@bookcatalog.local',  '$2a$10$.plpNFbws3ksPRcbE88Xve1.o/8jMBeZLXfVMIL75SuzX76RzfcIm', 'ADMIN', TRUE),
    ('reader', 'reader@bookcatalog.local', '$2a$10$svAKdHgxSZ8eYfGoC.2wROFmIpKHZNa2wCR4hKxFpClAHjTbDHU/u', 'USER',  TRUE);

-- Відгук читача на «Кобзар»: автор може видалити його протягом 24 год, інший USER — ні (403)
INSERT INTO comments (book_id, user_id, text, created_at) VALUES
    ((SELECT id FROM books WHERE title = 'Кобзар'), (SELECT id FROM users WHERE username = 'reader'),
     'Відгук демо-читача: автор може його видалити, інші читачі — ні.', DATEADD('MINUTE', -30, CURRENT_TIMESTAMP));
