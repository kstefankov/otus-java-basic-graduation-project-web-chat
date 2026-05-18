-- Создаёт последовательность для id групповых чатов (убывающая, начиная с -1).

CREATE SEQUENCE IF NOT EXISTS group_chat_id_seq START WITH -1 INCREMENT BY -1;