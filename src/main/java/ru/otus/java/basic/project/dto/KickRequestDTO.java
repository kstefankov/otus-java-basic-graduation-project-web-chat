package ru.otus.java.basic.project.dto;

import ru.otus.java.basic.project.exceptions.BadRequestException;

/**
 * DTO для запроса на принудительный выход (kick) пользователя администратором.
 * Содержит nickname отключаемого пользователя.
 */
public class KickRequestDTO implements Validatable {
    private String nickname;

    public KickRequestDTO() {
    }

    public KickRequestDTO(String nickname) {
        if (nickname != null) {
            this.nickname = nickname.trim();
        }
    }

    public String getNickname() {
        return nickname;
    }

    public void setNickname(String nickname) {
        if (nickname != null) {
            this.nickname = nickname.trim();
        }
    }

    @Override
    public void validate() {
        if (nickname == null || nickname.isBlank()) {
            throw new BadRequestException("Nickname is required");
        }
    }
}
