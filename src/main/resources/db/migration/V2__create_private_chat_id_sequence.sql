-- Создаёт последовательность для id приватных чатов (возрастающая, начиная с 1).

CREATE SEQUENCE IF NOT EXISTS private_chat_id_seq START WITH 1 INCREMENT BY 1;