package ru.otus.java.basic.project.dao;

import ru.otus.java.basic.project.entities.User;

import java.sql.SQLException;
import java.util.Optional;

/**
 * DAO интерфейс для работы с пользователями.
 * Добавляет методы поиска по имени, по имени и паролю, удаления.
 */
public interface UserDAO extends BaseDAO<User> {

    Optional<User> findByName(String nickname) throws SQLException;

    Optional<User> findByNameAndPassword(User user) throws SQLException;

    void deleteById(Long id) throws SQLException;

}
