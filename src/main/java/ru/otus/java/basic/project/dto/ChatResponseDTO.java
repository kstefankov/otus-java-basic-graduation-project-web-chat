package ru.otus.java.basic.project.dto;

import ru.otus.java.basic.project.entities.Chat;

import java.util.List;

/**
 * Ответ на запрос списка чатов пользователя.
 */
public class ChatResponseDTO {
    private List<Chat> chats;

    public ChatResponseDTO() {
    }

    public ChatResponseDTO(List<Chat> chats) {
        this.chats = chats;
    }

    public List<Chat> getChats() {
        return chats;
    }

    public void setChats(List<Chat> chats) {
        this.chats = chats;
    }
}
