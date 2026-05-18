-- Создаёт таблицу: chats.

CREATE TABLE IF NOT EXISTS chats
(
    id BIGINT PRIMARY KEY,
    type chat_type NOT NULL,
    name VARCHAR (255),
    created_at TIMESTAMP NOT NULL
);