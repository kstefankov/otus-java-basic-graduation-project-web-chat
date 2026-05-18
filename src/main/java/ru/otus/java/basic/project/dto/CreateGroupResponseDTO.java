package ru.otus.java.basic.project.dto;

/**
 * Ответ на создание группы: успех и id созданного чата.
 */
public class CreateGroupResponseDTO {
    private boolean success;
    private Long chatId;

    public CreateGroupResponseDTO() {
    }

    public CreateGroupResponseDTO(boolean success, Long chatId) {
        this.success = success;
        this.chatId = chatId;
    }

    public boolean getSuccess() {
        return success;
    }

    public void setSuccess(boolean success) {
        this.success = success;
    }

    public Long getChatId() {
        return chatId;
    }

    public void setChatId(Long chatId) {
        this.chatId = chatId;
    }
}
