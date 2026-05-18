-- Создаёт таблицу: reg_users.

CREATE TABLE reg_users
(
    id       BIGSERIAL PRIMARY KEY,
    nickname VARCHAR(255) UNIQUE NOT NULL,
    pwd      VARCHAR(255)        NOT NULL,
    role     roles DEFAULT 'USER',
    reg_date TIMESTAMP           NOT NULL,
    CONSTRAINT not_empty_credentials CHECK (nickname != '' AND pwd != '')
);