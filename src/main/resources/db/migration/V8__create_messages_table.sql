-- Создаёт таблицу: messages.

CREATE TABLE IF NOT EXISTS messages
(
    id BIGSERIAL PRIMARY KEY,
    chat_id BIGINT NOT NULL REFERENCES chats (id) ON DELETE CASCADE,
    user_id BIGINT NULL REFERENCES reg_users (id) ON DELETE CASCADE,
    content TEXT NOT NULL,
    type VARCHAR (10) DEFAULT 'TEXT',
    send_time TIMESTAMP NOT NULL
);