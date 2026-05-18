-- Добавляет начальную запись - администратора (из конфигурации)

INSERT INTO reg_users (nickname, pwd, role, reg_date)
    VALUES ('${ADMIN_NICKNAME}', '${ADMIN_PWD}', 'ADMIN', NOW())
    ON CONFLICT (nickname) DO NOTHING;