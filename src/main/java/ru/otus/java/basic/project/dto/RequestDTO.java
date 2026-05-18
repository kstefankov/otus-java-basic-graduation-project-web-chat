package ru.otus.java.basic.project.dto;

import ru.otus.java.basic.project.exceptions.BadRequestException;

/**
 * Универсальный DTO запроса для отправки сообщения.
 * Содержит chatId, recipientId (для создания приватного чата) и content.
 * Валидирует наличие chatId.
 */
public class RequestDTO implements Validatable {
    private Long chatId;
    private Long recipientId;
    private String content;

    public RequestDTO() {
    }

    public RequestDTO(Long chatId, Long recipientId, String content) {
        this.chatId = chatId;
        this.recipientId = recipientId;
        if (content != null) {
            this.content = content.trim();
        }
    }

    public Long getChatId() {
        return chatId;
    }

    public void setChatId(Long chatId) {
        this.chatId = chatId;
    }

    public Long getRecipientId() {
        return recipientId;
    }

    public void setRecipientId(Long recipientId) {
        this.recipientId = recipientId;
    }

    public String getContent() {
        if (content != null) {
            return content.trim();
        }
        return null;
    }

    public void setContent(String content) {
        this.content = content;
    }

    @Override
    public void validate() {
        if (chatId == null || chatId < 0) {
            throw new BadRequestException("Invalid chatId");
        }
    }
}
