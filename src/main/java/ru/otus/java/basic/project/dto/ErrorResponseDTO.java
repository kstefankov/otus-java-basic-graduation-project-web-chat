package ru.otus.java.basic.project.dto;

import com.fasterxml.jackson.annotation.JsonInclude;

import java.time.LocalDateTime;

/**
 * DTO для отправки клиенту информации об ошибке.
 * Включает HTTP статус, сообщение и временную метку.
 * Поле не включается в JSON, если равно null (аннотация NON_NULL).
 */
@JsonInclude(JsonInclude.Include.NON_NULL)
public class ErrorResponseDTO {
    private final int statusCode;
    private final String message;
    private LocalDateTime timestamp;

    public ErrorResponseDTO(int statusCode, String message) {
        this.statusCode = statusCode;
        this.message = message;
        this.timestamp = LocalDateTime.now();
    }

    public int getStatusCode() {
        return statusCode;
    }

    public String getMessage() {
        return message;
    }

    public LocalDateTime getTimestamp() {
        return timestamp;
    }

    public void setTimestamp(LocalDateTime timestamp) {
        this.timestamp = timestamp;
    }
}
