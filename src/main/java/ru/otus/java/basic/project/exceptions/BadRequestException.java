package ru.otus.java.basic.project.exceptions;

/**
 * Исключение для ошибок с кодом 400 (Bad Request).
 * Возникает при неверном формате запроса, отсутствии обязательных полей и т.п.
 */
public class BadRequestException extends ChatAPIException {
    private static final String message = "Bad Request";
    public BadRequestException() {
        super(400, message);
    }

    public BadRequestException(String msg) {
        super(400, msg);
    }
}
