package ru.otus.java.basic.project.processors;

import ru.otus.java.basic.project.dto.UserListResponseDTO;
import ru.otus.java.basic.project.RequestParser;
import ru.otus.java.basic.project.ResponseWriter;
import ru.otus.java.basic.project.SessionManager;

import java.io.OutputStream;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Процессор получения списка активных пользователей (GET /users).
 * Возвращает всех пользователей, у которых есть активная сессия, исключая текущего.
 */
public class UsersProcessor extends AuthenticationProcessor implements GetProcessor {
    private final SessionManager sessionManager;

    public UsersProcessor(SessionManager sessionManager) {
        this.sessionManager = sessionManager;
    }

    @Override
    public void handle(RequestParser requestParser, OutputStream out) throws Exception {
        SessionManager.UserSession session = authenticate(requestParser, sessionManager);
        if (session == null) {
            return;
        }

        List<Map<String, Object>> users = new ArrayList<>();
        for (SessionManager.UserSession u : sessionManager.getActiveSessions().values()) {
            if (!u.getUserId().equals(session.getUserId())) {
                Map<String, Object> map = new HashMap<>();
                map.put("id", u.getUserId());
                map.put("nickname", u.getNickname());
                users.add(map);
            }
        }

        ResponseWriter.sendJson(out, 200, new UserListResponseDTO<>(users));
    }
}
