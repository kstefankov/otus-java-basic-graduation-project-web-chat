package ru.otus.java.basic.project.dao;

import ru.otus.java.basic.project.datasources.DataSourcePool;
import ru.otus.java.basic.project.entities.User;
import ru.otus.java.basic.project.enums.Roles;

import java.sql.*;
import java.time.LocalDateTime;
import java.util.*;

/**
 * Реализация UserDAO с использованием JDBC.
 * Работает с таблицей reg_users.
 */
public class UserDAO_Impl implements UserDAO {
    private final DataSourcePool pool;

    public UserDAO_Impl(DataSourcePool pool) {
        this.pool = pool;
    }

    @Override
    public Optional<User> findById(Long userId) throws SQLException {
        String sql = "SELECT id, nickname, pwd, role, reg_date FROM reg_users WHERE id = ?;";
        try (Connection conn = pool.getConnection();
             PreparedStatement statement = conn.prepareStatement(sql)) {
            statement.setLong(1, userId);
            try (ResultSet resultSet = statement.executeQuery()) {
                if (resultSet.next()) {
                    return Optional.of(mapToUser(resultSet));
                }
                return Optional.empty();
            }
        }
    }

    @Override
    public List<User> findAll() throws SQLException {
        List<User> users = new ArrayList<>();
        String sql = "SELECT id, nickname, pwd, role, reg_date FROM reg_users;";
        try (Connection conn = pool.getConnection();
             PreparedStatement statement = conn.prepareStatement(sql)) {
            try (ResultSet resultSet = statement.executeQuery()) {
                while (resultSet.next()) {
                    users.add(mapToUser(resultSet));
                }

            }
            return Collections.unmodifiableList(users);
        }
    }

    @Override
    public User save(User user) throws SQLException {
        // Использован ON CONFLICT для проверки и предотвращения дубликатов по nickname на уровне БД
        String sql = "" +
                "INSERT INTO reg_users (nickname, pwd, role, reg_date) " +
                "VALUES (?, ?, ?::roles, ?) " +
                "ON CONFLICT (nickname) DO NOTHING;";
        try (Connection conn = pool.getConnection();
             PreparedStatement statement = conn.prepareStatement(
                     sql, Statement.RETURN_GENERATED_KEYS)) {
            statement.setString(1, user.getNickname());
            statement.setString(2, user.getPassword());
            statement.setObject(3, user.getRole().name(), Types.OTHER);
            statement.setObject(4, user.getCreated());
            statement.executeUpdate();
            try (ResultSet generatedKeys = statement.getGeneratedKeys()) {
                if (generatedKeys.next()) {
                    user.setId(generatedKeys.getLong(1));
                } else {
                    return null;
                }
            }
            return user;
        }
    }

    @Override
    public Optional<User> findByName(String nickname) throws SQLException {
        String sql = "" +
                "SELECT id, nickname, pwd, role, reg_date " +
                "FROM reg_users WHERE nickname = ?;";
        try (Connection conn = pool.getConnection();
             PreparedStatement statement = conn.prepareStatement(sql)) {
            statement.setString(1, nickname);
            try (ResultSet resultSet = statement.executeQuery()) {
                if (resultSet.next()) {
                    return Optional.of(mapToUser(resultSet));
                }
                return Optional.empty();
            }
        }
    }

    @Override
    public Optional<User> findByNameAndPassword(User user) throws SQLException {
        String sql = "" +
                "SELECT id, nickname, pwd, role, reg_date " +
                "FROM reg_users WHERE nickname = ? AND pwd = ?;";
        try (Connection conn = pool.getConnection();
             PreparedStatement statement = conn.prepareStatement(sql)) {
            statement.setString(1, user.getNickname());
            statement.setString(2, user.getPassword());
            try (ResultSet resultSet = statement.executeQuery()) {
                if (resultSet.next()) {
                    return Optional.of(mapToUser(resultSet));
                }
                return Optional.empty();
            }
        }
    }

    @Override
    public void deleteById(Long userId) throws SQLException {
        String sql = "DELETE FROM reg_users WHERE id = ?";
        try (Connection conn = pool.getConnection();
             PreparedStatement statement = conn.prepareStatement(sql)) {
            statement.setLong(1, userId);
            statement.executeUpdate();
        }
    }

    /**
     * Преобразует текущую строку таблицы ResultSet в объект User.
     */
    private User mapToUser(ResultSet rs) throws SQLException {
        User user = new User();
        user.setId(rs.getLong("id"));
        user.setNickname(rs.getString("nickname"));
        user.setPassword(rs.getString("pwd"));
        user.setRole(Roles.valueOf(rs.getString("role")));
        user.setCreated(rs.getObject("reg_date", LocalDateTime.class));
        return user;
    }
}
