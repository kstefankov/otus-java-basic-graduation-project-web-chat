-- Добавляет начальную запись - системный broadcast-чат (id=0).

INSERT INTO chats (id, type, name, created_at)
VALUES (0, 'BROADCAST', 'System', NOW()) ON CONFLICT (id) DO NOTHING;