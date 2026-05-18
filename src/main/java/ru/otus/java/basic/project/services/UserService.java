package ru.otus.java.basic.project.services;

import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import ru.otus.java.basic.project.dao.UserDAO;
import ru.otus.java.basic.project.dao.UserDAO_Impl;
import ru.otus.java.basic.project.dto.CredentialsRequestDTO;
import ru.otus.java.basic.project.datasources.DataSourcePool;
import ru.otus.java.basic.project.entities.User;

import java.sql.SQLException;
import java.util.Collections;
import java.util.List;

/**
 * Сервис для работы с пользователями (регистрация, аутентификация, удаление).
 */
public class UserService {
    private final UserDAO dao;

    private static final Logger log = LogManager.getLogger(UserService.class);

    public UserService(DataSourcePool pool) {
        this.dao = new UserDAO_Impl(pool);
    }

    /**
     * Находит пользователя по id.
     * @return объект User или null
     */
    public User findById(Long id) {
        try{
            if (id == null) {
                return null;
            }
            return dao.findById(id).orElse(null);
        }catch(SQLException e){
            log.error("Failed to find User by id: {}", id);
            return null;
        }
    }

    /**
     * Возвращает список всех пользователей.
     */
    public List<User> findAll() {
        try {
            return dao.findAll();
        } catch (SQLException e) {
            log.error("Failed to execute 'find all users' query: {}", e.getMessage());
            return Collections.emptyList();
        }
    }

    /**
     * Сохраняет нового пользователя из CredentialsRequestDTO.
     * @return сохранённый пользователь или null, если nickname уже существует
     * @throws SQLException при ошибке БД
     */
    public User save(CredentialsRequestDTO credentialsRequestDTO) throws SQLException {
        try {
            return dao.save(credentialsRequestDTO.convertToUser());
        } catch (SQLException e) {
            log.error("Failed to save user {}: {}", credentialsRequestDTO.getNickname(), e.getMessage());
            throw new SQLException(e);
        }
    }

    /**
     * Находит пользователя по nickname.
     */
    public User findByName(String nickname) {
        try {
            return dao.findByName(nickname).orElse(null);
        } catch (SQLException e) {
            log.error("Failed to execute 'find user by nickname' query {}: {}", nickname, e.getMessage());
            return null;
        }
    }

    /**
     * Аутентификация: поиск по паре nickname/password.
     */
    public User findByNameAndPassword(CredentialsRequestDTO credentials) {
        try {
            return dao.findByNameAndPassword(credentials.convertToUser()).orElse(null);
        } catch (SQLException e) {
            log.error("Failed to execute 'find user by nickname and pwd' query '{}' = '{}': {}",
                    credentials.getNickname(), credentials.getPassword(), e.getMessage());
            return null;
        }
    }

    /**
     * Удаляет пользователя по ID (и каскадно его сообщения, участие в чатах).
     */
    public void deleteById(Long userId) throws SQLException {
        try {
            dao.deleteById(userId);
        } catch (SQLException e) {
            log.error("Failed to delete user {}: {}", userId, e.getMessage());
            throw new SQLException(e);
        }
    }
}
