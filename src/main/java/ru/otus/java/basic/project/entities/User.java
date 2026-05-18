package ru.otus.java.basic.project.entities;

import ru.otus.java.basic.project.enums.Roles;

import java.time.LocalDateTime;
import java.util.Objects;

/**
 * Сущность пользователя (зарегистрированного в системе).
 * Хранит логин (nickname), пароль, роль и дату регистрации.
 */
//TODO: реализовать иную систему хранения и работы с паролями
public class User {
    private Long id;
    private String nickname;
    private String password;
    private Roles role;
    private LocalDateTime created;

    public User() {
    }

    public User(String name, String password, Roles role) {
        this.nickname = name;
        this.password = password;
        this.role = role;
        this.created = LocalDateTime.now();
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getNickname() {
        return nickname;
    }

    public LocalDateTime getCreated() {
        return created;
    }

    public void setNickname(String nickname) {
        this.nickname = nickname;
    }

    public String getPassword() {
        return password;
    }

    public void setPassword(String password) {
        this.password = password;
    }

    public Roles getRole() {
        return role;
    }

    public void setRole(Roles role) {
        this.role = role;
    }

    public void setCreated(LocalDateTime created) {
        this.created = created;
    }

    @Override
    public boolean equals(Object o) {
        if (o == null || getClass() != o.getClass()) return false;
        User user = (User) o;
        return Objects.equals(id, user.id) && Objects.equals(nickname, user.nickname) &&
                Objects.equals(password, user.password) && role == user.role &&
                Objects.equals(created, user.created);
    }

    @Override
    public int hashCode() {
        return Objects.hash(id, nickname, password, role, created);
    }

    @Override
    public String toString() {
        return "User{" +
                "id=" + id +
                ", name='" + nickname + '\'' +
                ", password='" + password + '\'' +
                ", role=" + role +
                ", created=" + created +
                '}';
    }
}
