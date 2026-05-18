-- Создаёт ENUM-тип "chat_type" со значениями 'PRIVATE', 'GROUP', 'BROADCAST'.

CREATE TYPE chat_type AS ENUM ('PRIVATE', 'GROUP', 'BROADCAST');