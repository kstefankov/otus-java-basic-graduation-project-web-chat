package ru.otus.java.basic.project.exceptions;

/**
 * Исключение для ошибок с кодом 403 (Forbidden).
 * Возникает, когда пользователь не имеет прав для выполнения операции.
 */
public class ForbiddenException extends ChatAPIException {
    private static final String message = "Access denied";
    public ForbiddenException() {
        super(403, message);
    }

    public ForbiddenException(String msg) {
        super(403, msg);
    }
}
