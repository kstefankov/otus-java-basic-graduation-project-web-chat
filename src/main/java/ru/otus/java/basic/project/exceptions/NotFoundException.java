package ru.otus.java.basic.project.exceptions;

/**
 * Исключение для ошибок с кодом 404 (Not Found).
 * Возникает, когда запрашиваемый ресурс (чат, пользователь) не существует.
 */
public class NotFoundException extends ChatAPIException {
    private static final String message = "Not Found";
    public NotFoundException() {
        super(404, message);
    }

    public NotFoundException(String msg) {
        super(404, msg);
    }
}
