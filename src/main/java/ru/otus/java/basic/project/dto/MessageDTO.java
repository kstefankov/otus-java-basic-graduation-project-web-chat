package ru.otus.java.basic.project.dto;

import ru.otus.java.basic.project.entities.Message;
import ru.otus.java.basic.project.enums.MessageType;

/**
 * DTO для отправки нового сообщения.
 * Преобразуется в сущность Message через метод convertToMessage().
 */
public class MessageDTO {
    private Long chatId;
    private Long userId;
    private String content;
    private MessageType type;

    public MessageDTO() {
    }

    public MessageDTO(Long chatId, Long userId, String content) {
        this.chatId = chatId;
        this.userId = userId;
        if (content != null) {
            this.content = content.trim();
        }
        this.type = MessageType.TEXT;
    }

    public Long getChatId() {
        return chatId;
    }

    public void setChatId(Long chatId) {
        this.chatId = chatId;
    }

    public Long getUserId() {
        return userId;
    }

    public void setUserId(Long userId) {
        this.userId = userId;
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

    public MessageType getType() {
        return type;
    }

    public void setType(MessageType type) {
        this.type = type;
    }

    public Message convertToMessage() {
        return new Message(chatId, userId, content, type);
    }
}
