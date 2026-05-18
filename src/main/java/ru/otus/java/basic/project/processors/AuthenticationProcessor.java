package ru.otus.java.basic.project.processors;

import ru.otus.java.basic.project.exceptions.BadRequestException;
import ru.otus.java.basic.project.exceptions.UnauthorizedException;
import ru.otus.java.basic.project.RequestParser;
import ru.otus.java.basic.project.SessionManager;

/**
 * Абстрактный базовый класс для процессоров, требующих аутентификации.
 * Содержит методы извлечения токена из заголовка Authorization и проверки валидности токена через SessionManager.
 */
public abstract class AuthenticationProcessor {

    /**
     * Аутентифицирует запрос: извлекает Bearer-токен и проверяет его через SessionManager.
     * @param parser разобранный HTTP-запрос
     * @param sessionManager менеджер сессий
     * @return объект UserSession, если токен валиден
     * @throws BadRequestException если токен отсутствует
     * @throws UnauthorizedException если токен недействителен
     */
    protected SessionManager.UserSession authenticate(RequestParser parser, SessionManager sessionManager) {
        String token = extractToken(parser);
        if (token == null) {
            throw new BadRequestException("Missing authorization token");
        }
        SessionManager.UserSession session = sessionManager.validateToken(token);
        if (session == null) {
            throw new UnauthorizedException("Invalid token");
        }
        return session;
    }

    /**
     * Извлекает токен из заголовка Authorization (схема Bearer).
     * @param request разобранный запрос
     * @return строка токена или null, если заголовок отсутствует или имеет неверный формат
     */
    protected String extractToken(RequestParser request) {
        String auth = request.getHeaders().get("authorization");
        if (auth != null && auth.startsWith("Bearer ")) return auth.substring(7);
        return null;
    }
}
