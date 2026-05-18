package ru.otus.java.basic.project.dto;

/**
 * DTO для представления участника чата.
 * Содержит nickname и ID пользователя.
 */
public class ParticipantDTO {
    private String nickname;
    private Long id;

    public ParticipantDTO() {
    }

    public ParticipantDTO(String nickname, Long id) {
        this.nickname = nickname;
        this.id = id;
    }

    public String getNickname() {
        return nickname;
    }

    public void setNickname(String nickname) {
        this.nickname = nickname;
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }
}
