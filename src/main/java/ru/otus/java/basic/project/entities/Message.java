package ru.otus.java.basic.project.entities;

import ru.otus.java.basic.project.enums.MessageType;

import java.time.LocalDateTime;
import java.util.Objects;

/**
 * Сущность сообщения в чате.
 * Содержит идентификатор, id чата, id отправителя, текст, тип, время отправки.
 */
public class Message {
    private Long id;
    private Long chatId;
    private Long userId;
    private String content;
    private MessageType type;
    private LocalDateTime sendTime;

    private String nickname;

    public Message() {
    }

    public Message(Long chatId, Long userId, String content) {
        this.chatId = chatId;
        this.userId = userId;
        this.content = content;
        this.type = MessageType.TEXT;
        this.sendTime = LocalDateTime.now();
    }

    public Message(Long chatId, Long userId, String content, MessageType type) {
        this.chatId = chatId;
        this.userId = userId;
        this.content = content;
        this.type = type;
        this.sendTime = LocalDateTime.now();
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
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
        return content;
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

    public LocalDateTime getSendTime() {
        return sendTime;
    }

    public void setSendTime(LocalDateTime sendTime) {
        this.sendTime = sendTime;
    }

    public String getNickname() {
        return nickname;
    }

    public void setNickname(String nickname) {
        this.nickname = nickname;
    }

    @Override
    public boolean equals(Object o) {
        if (o == null || getClass() != o.getClass()) return false;
        Message message = (Message) o;
        return Objects.equals(id, message.id) && Objects.equals(chatId, message.chatId) && Objects.equals(userId, message.userId) && Objects.equals(content, message.content) && type == message.type && Objects.equals(sendTime, message.sendTime) && Objects.equals(nickname, message.nickname);
    }

    @Override
    public int hashCode() {
        return Objects.hash(id, chatId, userId, content, type, sendTime, nickname);
    }

    @Override
    public String toString() {
        return "Message{" +
                "id=" + id +
                ", chatId=" + chatId +
                ", userId=" + userId +
                ", content='" + content + '\'' +
                ", type=" + type +
                ", sendTime=" + sendTime +
                ", nickname='" + nickname + '\'' +
                '}';
    }
}

