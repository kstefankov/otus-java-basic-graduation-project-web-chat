package ru.otus.java.basic.project.dao;

import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import ru.otus.java.basic.project.datasources.DataSourcePool;
import ru.otus.java.basic.project.entities.Chat;
import ru.otus.java.basic.project.enums.ChatType;

import java.sql.*;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * Реализация ChatDAO с использованием JDBC.
 * Обеспечивает потокобезопасное создание приватных чатов с обработкой конфликтов.
 * Работает с таблицами chats, chat_participants.
 */
public class ChatDAO_Impl implements ChatDAO {
    private final DataSourcePool pool;

    private static final Logger log = LogManager.getLogger(ChatDAO_Impl.class);

    public ChatDAO_Impl(DataSourcePool pool) {
        this.pool = pool;
    }

    @Override
    public Optional<Chat> findById(Long id) throws SQLException {
        String sql = "SELECT id, type, name, created_at FROM chats WHERE id = ?";
        try (Connection conn = pool.getConnection();
             PreparedStatement statement = conn.prepareStatement(sql)) {
            statement.setLong(1, id);
            try (ResultSet rs = statement.executeQuery()) {
                if (rs.next()) {
                    return Optional.of(mapToChat(rs));
                }
            }
        }
        return Optional.empty();
    }

    /**
     * Создаёт приватный чат с автоматической обработкой состояния гонки.
     * Использует последовательности для генерации ID и повторные попытки при конфликте уникальности.
     */
    @Override
    public Chat createPrivate(Long user1, Long user2) throws SQLException {
        // Нормализация порядка id для единообразия поиска
        Long first = Math.min(user1, user2);
        Long second = Math.max(user1, user2);

        int maxRetries = 3;
        SQLException lastException = null;

        for (int attempt = 1; attempt <= maxRetries; attempt++) {
            try {
                // Проверяем, не существует ли уже чат между этими пользователями
                Long existingChatId = findPrivateChatBetween(first, second);
                if (existingChatId != null) {
                    return findById(existingChatId).get();
                }
                // Генерируем новый id из последовательности для приватных чатов
                Long nextId = generateNextPrivateId();
                Chat chat = new Chat();
                chat.setId(nextId);
                chat.setType(ChatType.PRIVATE);
                chat.setCreatedAt(LocalDateTime.now());

                String sql = "INSERT INTO chats (id, type, name, created_at) " +
                        "VALUES (?, ?::chat_type, NULL, ?);";

                try (Connection conn = pool.getConnection();
                     PreparedStatement statement = conn.prepareStatement(sql)) {
                    statement.setLong(1, chat.getId());
                    statement.setObject(2, chat.getType().name(), Types.OTHER);
                    statement.setObject(3, chat.getCreatedAt());
                    statement.executeUpdate();
                    log.debug("Created private chat with id {}", nextId);
                }

                // Добавляем обоих участников
                addParticipant(nextId, first);
                addParticipant(nextId, second);

                return chat;
            } catch (SQLException e) {
                lastException = e;
                String sqlState = e.getSQLState();

                // Обработка ошибки уникальности (конкурентное создание)
                if ("23505".equals(sqlState)) {
                    log.debug("Unique violation attempted {}: " +
                            "another thread created the chat. Retrying...", attempt);

                    // Пытаемся найти чат, созданный параллельным потоком
                    Long retryChatId = findPrivateChatBetween(first, second);
                    if (retryChatId != null) {
                        return findById(retryChatId).get();
                    }

                    if (attempt < maxRetries) {
                        try {
                            // Небольшая задержка перед повторной попыткой
                            Thread.sleep(50L * attempt);
                        } catch (InterruptedException ie) {
                            Thread.currentThread().interrupt();
                            throw new SQLException("Interrupted while retrying private chat creation", ie);
                        }
                        continue;
                    }
                }
                throw e;
            }
        }
        throw new SQLException("Failed to create private chat after " + maxRetries + " attempts: " +
                lastException.getMessage(), lastException);
    }

    @Override
    public Long findPrivateChatBetween(Long user1, Long user2) throws SQLException {
        Long first = Math.min(user1, user2);
        Long second = Math.max(user1, user2);

        String sql = "" +
                "SELECT cp1.chat_id FROM chat_participants cp1 " +
                "JOIN chat_participants cp2 ON cp1.chat_id = cp2.chat_id " +
                "JOIN chats c ON cp1.chat_id = c.id " +
                "WHERE cp1.user_id = ? AND cp2.user_id = ? AND c.type = 'PRIVATE'";

        try (Connection conn = pool.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setLong(1, first);
            stmt.setLong(2, second);
            try (ResultSet rs = stmt.executeQuery()) {
                if (rs.next()) {
                    return rs.getLong(1);
                }
            }
        }
        return null;
    }

    /**
     * Генерирует следующий id для приватного чата (положительные значения больше 0 значения, возрастающая последовательность)
     */
    private Long generateNextPrivateId() throws SQLException {
        String sql = "SELECT nextval('private_chat_id_seq')";
        try (Connection conn = pool.getConnection();
             PreparedStatement statement = conn.prepareStatement(sql);
             ResultSet rs = statement.executeQuery()) {
            if (rs.next()) {
                return rs.getLong(1);
            }
            throw new SQLException("Failed to generate private chat ID");
        }
    }

    @Override
    public Chat createGroup(String name, Long creatorId) throws SQLException {
        Long newId = generateNextGroupId();
        Chat chat = new Chat();
        chat.setId(newId);
        chat.setType(ChatType.GROUP);
        chat.setName(name);
        chat.setCreatedAt(LocalDateTime.now());

        String sql = "INSERT INTO chats (id, type, name, created_at) VALUES (?, ?::chat_type, ?, ?)";
        try (Connection conn = pool.getConnection();
             PreparedStatement statement = conn.prepareStatement(sql)) {
            statement.setLong(1, newId);
            statement.setObject(2, chat.getType().name(), Types.OTHER);
            statement.setString(3, name);
            statement.setObject(4, chat.getCreatedAt());
            statement.executeUpdate();
            log.debug("Created group chat with id {}, name {}", newId, name);
        }
        // Создатель автоматически становится участником
        addParticipant(newId, creatorId);
        return chat;
    }

    /**
     * Генерирует следующий id для группового чата (отрицательные значения, убывающая последовательность).
     */
    private Long generateNextGroupId() throws SQLException {
        String sql = "SELECT nextval('group_chat_id_seq')";
        try (Connection conn = pool.getConnection();
             PreparedStatement statement = conn.prepareStatement(sql);
             ResultSet rs = statement.executeQuery()) {
            if (rs.next()) {
                return rs.getLong(1);
            }
            throw new SQLException("Failed to generate group chat ID");
        }
    }

    @Override
    public void addParticipant(Long chatId, Long userId) throws SQLException {
        String sql = "" +
                "INSERT INTO chat_participants (chat_id, user_id, joined_at) " +
                "VALUES (?, ?, ?)";
        try (Connection conn = pool.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setLong(1, chatId);
            stmt.setLong(2, userId);
            stmt.setObject(3, LocalDateTime.now());
            stmt.executeUpdate();
        }
    }

    @Override
    public boolean isParticipant(Long chatId, Long userId) throws SQLException {
        Chat chat = findById(chatId).orElse(null);
        if (chat == null) return false;
        // Для broadcast-чата все пользователи считаются участниками
        if (chat.getType() == ChatType.BROADCAST) return true;

        String sql = "SELECT 1 FROM chat_participants WHERE chat_id = ? AND user_id = ?";
        try (Connection conn = pool.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setLong(1, chatId);
            stmt.setLong(2, userId);
            try (ResultSet rs = stmt.executeQuery()) {
                return rs.next();
            }
        }
    }

    @Override
    public Long getSecondUserId(Long chatId, Long userId) throws SQLException {
        Chat chat = findById(chatId).orElse(null);
        if (chat == null || chat.getType() != ChatType.PRIVATE) {
            throw new SQLException("Chat is not private or does not exist");
        }
        String sql = "" +
                "SELECT user_id FROM chat_participants " +
                "WHERE chat_id = ? AND user_id != ? LIMIT 1";
        try (Connection conn = pool.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setLong(1, chatId);
            stmt.setLong(2, userId);
            ResultSet rs = stmt.executeQuery();
            if (rs.next()) {
                return rs.getLong("user_id");
            }
            log.debug("Second participant not found in private chat {}", chatId);
            return null;
        }
    }

    @Override
    public List<Chat> findChatsForUser(Long userId) throws SQLException {
        List<Chat> result = new ArrayList<>();
        // Всегда добавляем системный broadcast-чат (id=0), если он существует
        Chat broadcast = findById(0L).orElse(null);
        if (broadcast != null) result.add(broadcast);
        String sql = "" +
                "SELECT c.* FROM chats c " +
                "JOIN chat_participants cp " +
                "ON c.id = cp.chat_id " +
                "WHERE cp.user_id = ?";
        try (Connection conn = pool.getConnection();
             PreparedStatement statement = conn.prepareStatement(sql)) {
            statement.setLong(1, userId);
            try (ResultSet rs = statement.executeQuery()) {
                while (rs.next()) {
                    result.add(mapToChat(rs));
                }
            }
        }
        return result;
    }

    @Override
    public List<Chat> findAll() throws SQLException {
        String sql = "SELECT id, type, name, created_at FROM chats";
        List<Chat> result = new ArrayList<>();
        try (Connection conn = pool.getConnection();
             PreparedStatement statement = conn.prepareStatement(sql);
             ResultSet rs = statement.executeQuery()) {
            while (rs.next()) {
                result.add(mapToChat(rs));
            }
        }
        return result;
    }

    /**
     * Метод сохранения чата не реализован.
     * Для создания чатов используются специализированные методы createGroup / createPrivate.
     */
    @Override
    public Chat save(Chat chat) throws SQLException {
        log.info("Method save is empty in ChatDAO_Impl");
        return null;
    }

    @Override
    public List<Long> getParticipants(Long chatId) throws SQLException {
        String sql = "SELECT user_id FROM chat_participants WHERE chat_id = ?";
        List<Long> result = new ArrayList<>();
        try (Connection conn = pool.getConnection();
             PreparedStatement statement = conn.prepareStatement(sql)) {
            statement.setLong(1, chatId);
            try (ResultSet rs = statement.executeQuery()) {
                while (rs.next()) {
                    result.add(rs.getLong("user_id"));
                }
            }
        }
        return result;
    }

    /**
     * Преобразует текущую строку таблицы ResultSet в объект Chat.
     */
    private Chat mapToChat(ResultSet rs) throws SQLException {
        Chat chat = new Chat();
        chat.setId(rs.getLong("id"));
        chat.setType(ChatType.valueOf(rs.getString("type")));
        chat.setName(rs.getString("name"));
        chat.setCreatedAt(rs.getObject("created_at", LocalDateTime.class));
        return chat;
    }
}
