package ru.otus.java.basic.project.processors;

import ru.otus.java.basic.project.RequestParser;
import ru.otus.java.basic.project.ResponseWriter;
import ru.otus.java.basic.project.SessionManager;

import java.io.OutputStream;

/**
 * Процессор выхода из системы: POST /logout.
 * Инвалидирует токен сессии (если передан).
 */
public class LogoutProcessor extends AuthenticationProcessor implements PostProcessor {
    private final SessionManager sessionManager;

    public LogoutProcessor(SessionManager sessionManager) {
        this.sessionManager = sessionManager;
    }

    @Override
    public void handle(RequestParser requestParser, OutputStream out) throws Exception {
        String token = extractToken(requestParser);

        if (token != null) {
            sessionManager.invalidateToken(token);
        }
        ResponseWriter.sendEmpty(out, 200);
    }
}
