package ru.otus.java.basic.project.dto;

import ru.otus.java.basic.project.enums.Roles;

/**
 * DTO ответа на успешную регистрацию или логин.
 * Возвращает флаг успеха, id пользователя, nickname, роль и сгенерированный токен сессии.
 */
public class LogRegResponseDTO {
    private boolean success;
    private Long userId;
    private String nickname;
    private Roles role;
    private String token;

    public LogRegResponseDTO(boolean success, Long userId, String nickname, Roles role, String token) {
        this.success = success;
        this.userId = userId;
        this.nickname = nickname;
        this.role = role;
        this.token = token;
    }

    public boolean getSuccess() {
        return success;
    }

    public void setSuccess(boolean success) {
        this.success = success;
    }

    public Long getUserId() {
        return userId;
    }

    public void setUserId(Long userId) {
        this.userId = userId;
    }

    public String getNickname() {
        return nickname;
    }

    public void setNickname(String nickname) {
        this.nickname = nickname;
    }

    public Roles getRole() {
        return role;
    }

    public void setRole(Roles role) {
        this.role = role;
    }

    public String getToken() {
        return token;
    }

    public void setToken(String token) {
        this.token = token;
    }
}
