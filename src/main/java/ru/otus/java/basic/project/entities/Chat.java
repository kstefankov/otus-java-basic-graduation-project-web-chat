package ru.otus.java.basic.project.entities;

import ru.otus.java.basic.project.enums.ChatType;

import java.time.LocalDateTime;
import java.util.Objects;

/**
 * Сущность чата. Представляет как приватный чат (1-1), так и групповой чат или системный broadcast.
 * Содержит идентификатор, тип, название (для группы) и время создания.
 */
public class Chat {
    private Long id;
    private ChatType type;
    private String name;
    private LocalDateTime createdAt;

    public Chat() {
    }

    public Chat(ChatType type, String name, LocalDateTime createdAt) {
        this.type = type;
        this.name = name;
        this.createdAt = createdAt;
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public ChatType getType() {
        return type;
    }

    public void setType(ChatType type) {
        this.type = type;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(LocalDateTime createdAt) {
        this.createdAt = createdAt;
    }

    @Override
    public boolean equals(Object o) {
        if (o == null || getClass() != o.getClass()) return false;
        Chat chat = (Chat) o;
        return Objects.equals(id, chat.id) && type == chat.type && Objects.equals(name, chat.name) && Objects.equals(createdAt, chat.createdAt);
    }

    @Override
    public int hashCode() {
        return Objects.hash(id, type, name, createdAt);
    }

    @Override
    public String toString() {
        return "Chat{" +
                "id=" + id +
                ", type=" + type +
                ", name='" + name + '\'' +
                ", createdAt=" + createdAt +
                '}';
    }
}
