package ru.otus.java.basic.project.dto;

import ru.otus.java.basic.project.entities.Message;

import java.util.List;

/**
 * DTO ответа для long polling запроса сообщений.
 * Содержит список новых сообщений для чата.
 */
public class LongPollResponseDTO {
    private List<Message> messages;

    public LongPollResponseDTO(List<Message> messages) {
        this.messages = messages;
    }

    public List<Message> getMessages() {
        return messages;
    }

    public void setMessages(List<Message> messages) {
        this.messages = messages;
    }
}
