-- Лаб 9: облікові записи для Spring Security. Нова версія схеми — новий файл міграції:
-- V1/V2 уже застосовані й захищені контрольними сумами, тому не змінюються.

ALTER TABLE users ADD COLUMN email VARCHAR(254);
ALTER TABLE users ADD COLUMN enabled BOOLEAN DEFAULT TRUE NOT NULL;    -- FALSE, доки e-mail не підтверджено
ALTER TABLE users ADD COLUMN confirmation_code VARCHAR(64);             -- одноразовий код із листа /confirm?code=…

ALTER TABLE users ADD CONSTRAINT uk_users_email UNIQUE (email);
ALTER TABLE users ADD CONSTRAINT uk_users_confirmation_code UNIQUE (confirmation_code);

-- users.password (VARCHAR(100), V1) зберігає BCrypt-хеш ($2a$10$…, 60 символів).
-- Користувачі, створені як автори відгуків до лаб 9, мають password = NULL і увійти не можуть.
