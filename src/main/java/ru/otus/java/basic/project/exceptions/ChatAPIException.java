package ru.otus.java.basic.project.exceptions;

/**
 * Базовое исключение, выбрасываемое при ошибках в работе API чата.
 * Содержит HTTP-статус код, который будет отправлен клиенту.
 */
public class ChatAPIException extends RuntimeException {
    private final int statusCode;

    public ChatAPIException(int statusCode, String message) {
        super(message);
        this.statusCode = statusCode;
    }

    public int getStatusCode() {
        return statusCode;
    }

}
