package ru.otus.java.basic.project.dao;

import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import ru.otus.java.basic.project.datasources.DataSourcePool;
import ru.otus.java.basic.project.entities.Message;
import ru.otus.java.basic.project.enums.MessageType;

import java.sql.*;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.LinkedList;
import java.util.List;
import java.util.Optional;

/**
 * Реализация MessageDAO с использованием JDBC.
 * Поддерживает вставку сообщений с возвращением сгенерированного id.
 * Работает с таблицей messages.
 */
public class MessageDAO_Impl implements MessageDAO {
    private final DataSourcePool pool;
    private static final Logger log = LogManager.getLogger(MessageDAO_Impl.class);

    public MessageDAO_Impl(DataSourcePool pool) {
        this.pool = pool;
    }

    @Override
    public List<Message> findAfter(Long chatId, Long lastId) throws SQLException {
        String sql = "" +
                "SELECT m.id, m.chat_id, m.user_id, m.content, m.type, m.send_time, u.nickname " +
                "FROM messages m JOIN reg_users u ON m.user_id = u.id " +
                "WHERE m.chat_id = ? AND m.id > ? ORDER BY m.id ASC";
        List<Message> result = new ArrayList<>();
        try (Connection conn = pool.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setLong(1, chatId);
            stmt.setLong(2, lastId);
            try (ResultSet rs = stmt.executeQuery()) {
                while (rs.next()) {
                    result.add(mapToMessage(rs));
                }
            }
        }
        return result;
    }

    @Override
    public List<Message> findSeveralLast(Long chatId, int limit) throws SQLException {
        // Запрос возвращает последние limit сообщений в обратном порядке, затем разворачиваем
        String sql = "" +
                "SELECT m.id, m.chat_id, m.user_id, m.content, m.type, m.send_time, u.nickname " +
                "FROM messages m JOIN reg_users u ON m.user_id = u.id " +
                "WHERE m.chat_id = ? ORDER BY m.id DESC LIMIT ?";
        List<Message> messages = new LinkedList<>();
        try (Connection conn = pool.getConnection();
             PreparedStatement statement = conn.prepareStatement(sql)) {
            statement.setLong(1, chatId);
            statement.setLong(2, limit);
            try (ResultSet rs = statement.executeQuery()) {
                while (rs.next()) {
                    // Добавляем в начало, чтобы восстановить хронологический порядок, использован LinkedList с базовой сложностью добавления в начало О(1)
                    messages.add(0, mapToMessage(rs));
                }
            }
        }
        return messages;
    }

    @Override
    public Optional<Message> findById(Long id) throws SQLException {
        String sql = "" +
                "SELECT m.id, m.chat_id, m.user_id, m.content, m.type, m.send_time, u.nickname " +
                "FROM messages m JOIN reg_users u ON m.user_id = u.id WHERE m.id = ?";
        try (Connection conn = pool.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setLong(1, id);
            try (ResultSet rs = stmt.executeQuery()) {
                if (rs.next()) return Optional.of(mapToMessage(rs));
            }
        }
        return Optional.empty();
    }

    /**
     * Метод сохранения чата не реализован.
     * Для пока нет необходимости поиска всех сообщений.
     */
    @Override
    public List<Message> findAll() throws SQLException {
        log.debug("Method findAll not implemented yet, returning empty list");
        return List.of();
    }

    @Override
    public Message save(Message msg) throws SQLException {
        String sql = "" +
                "INSERT INTO messages (chat_Id, user_Id, content, type, send_time) " +
                "VALUES (?, ?, ?, ?::message_type, ?);";
        try (Connection conn = pool.getConnection();
             PreparedStatement statement = conn.prepareStatement(
                     sql, Statement.RETURN_GENERATED_KEYS)) {
            statement.setLong(1, msg.getChatId());
            statement.setLong(2, msg.getUserId());
            statement.setString(3, msg.getContent());
            statement.setObject(4, msg.getType().name(), Types.OTHER);
            statement.setObject(5, msg.getSendTime());
            statement.executeUpdate();
            try (ResultSet generatedKeys = statement.getGeneratedKeys()) {
                if (generatedKeys.next()) {
                    msg.setId(generatedKeys.getLong(1));
                }
            }
            log.debug("Saved message id {}, senderId {}", msg.getId(), msg.getChatId());
            return msg;
        }
    }

    /**
     * Преобразует текущую строку таблицы ResultSet в объект Message.
     */
    private Message mapToMessage(ResultSet rs) throws SQLException {
        Message msg = new Message();
        msg.setId(rs.getLong("id"));
        msg.setChatId(rs.getLong("chat_id"));
        msg.setUserId(rs.getLong("user_id"));
        msg.setContent(rs.getString("content"));
        msg.setType(MessageType.valueOf(rs.getString("type")));
        msg.setSendTime(rs.getObject("send_time", LocalDateTime.class));
        msg.setNickname(rs.getString("nickname"));
        return msg;
    }
}
