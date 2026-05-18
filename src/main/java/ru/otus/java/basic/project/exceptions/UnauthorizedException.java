package ru.otus.java.basic.project.exceptions;

/**
 * Исключение для ошибок с кодом 401 (Unauthorized).
 * Возникает при отсутствии или недействительном токене авторизации.
 */
public class UnauthorizedException extends ChatAPIException {
    private static final String message = "Unauthorized";
    public UnauthorizedException() {
        super(401, message);
    }

    public UnauthorizedException(String msg) {
        super(401, msg);
    }
}
