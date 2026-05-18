package ru.otus.java.basic.project.dto;

/**
 * Базовый DTO ответа для операций с сообщениями.
 * Сообщает об успехе операции и ID созданного сообщения (или ID чата при создании приватного чата).
 */
public class ResponseDTO {
    private boolean success;
    private Long messageId;

    public ResponseDTO() {
    }

    public ResponseDTO(boolean success, Long messageId) {
        this.success = success;
        this.messageId = messageId;
    }

    public boolean isSuccess() {
        return success;
    }

    public void setSuccess(boolean success) {
        this.success = success;
    }

    public Long getMessageId() {
        return messageId;
    }

    public void setMessageId(Long messageId) {
        this.messageId = messageId;
    }
}

