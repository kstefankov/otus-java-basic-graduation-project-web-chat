package ru.otus.java.basic.project.dto;

import ru.otus.java.basic.project.entities.User;
import ru.otus.java.basic.project.enums.Roles;
import ru.otus.java.basic.project.exceptions.BadRequestException;
import ru.otus.java.basic.project.initAppConfiguration.AppPropertiesConfig;

/**
 * Учётные данные (логин/пароль) для регистрации или входа.
 */
public class CredentialsRequestDTO implements Validatable {
    private final static int minNicknameLength = AppPropertiesConfig.getInt("validation.nickname.min", 3);
    private final static int maxNicknameLength = AppPropertiesConfig.getInt("validation.nickname.max", 20);
    private final static int minPasswordLength = AppPropertiesConfig.getInt("validation.password.min", 4);
    private String nickname;
    private String password;

    public CredentialsRequestDTO() {
    }

    public CredentialsRequestDTO(String nickname, String password) {
        this.nickname = nickname;
        this.password = password;
    }

    public String getNickname() {
        return nickname;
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

    /**
     * Преобразует CredentialsDTO в сущность User с ролью USER.
     */
    public User convertToUser() {
        return new User(
                this.nickname,
                this.password,
                Roles.USER
        );
    }

    @Override
    public void validate() {
        if (nickname == null || nickname.isBlank() || nickname.length() < minNicknameLength
                || nickname.length() > maxNicknameLength) {
            throw new BadRequestException("Invalid login format (login should be between " + minNicknameLength +
                    " and " + maxNicknameLength + " symbols)");
        }
        if (password == null || password.isBlank() || password.length() < minPasswordLength) {
            throw new BadRequestException("Invalid password length (should be at least " + minPasswordLength +
                    " symbols)");
        }
    }
}
