package ru.otus.java.basic.project.services;

import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import ru.otus.java.basic.project.dao.ChatDAO;
import ru.otus.java.basic.project.dao.ChatDAO_Impl;
import ru.otus.java.basic.project.datasources.DataSourcePool;
import ru.otus.java.basic.project.entities.Chat;

import java.sql.SQLException;
import java.util.List;
import java.util.Optional;

/**
 * Сервис для работы с чатами. Служит прослойкой между контроллерами (процессорами) и DAO.
 * Логирует ошибки, транслирует исключения.
 */
public class ChatService {
    private final ChatDAO dao;

    private static final Logger log = LogManager.getLogger(ChatService.class);

    public ChatService(DataSourcePool pool) {
        this.dao = new ChatDAO_Impl(pool);
    }

    /**
     * Находит чат по id.
     * @param id идентификатор
     * @return объект Chat или null, если не найден
     * @throws SQLException при ошибке БД
     */
    public Chat findById(Long id) throws SQLException {
        try {
            Optional<Chat> optional = dao.findById(id);
            return optional.orElse(null);
        } catch (SQLException e) {
            log.error("Failed to get chat {} from DB {}", id, e.getMessage());
            throw new SQLException(e);
        }
    }

    /**
     * Создаёт приватный чат между двумя пользователями.
     * @param user1 id первого пользователя
     * @param user2 id второго пользователя
     * @return созданный или существующий чат
     */
    public Chat createPrivate(Long user1, Long user2) throws SQLException {
        try {
            return dao.createPrivate(user1, user2);
        } catch (SQLException e) {
            log.error("Failed to create private chat between {} and {}. {}",
                    user1, user2, e.getMessage());
            throw new SQLException(e);
        }
    }

    /**
     * Возвращает ID приватного чата между двумя пользователями.
     * @return ID или null
     */
    public Long findPrivateChatBetween(Long user1, Long user2) throws SQLException {
        try {
            return dao.findPrivateChatBetween(user1, user2);
        } catch (SQLException e) {
            log.error("Failed to get chatId of a private chat between {} and {}. {}",
                    user1, user2, e.getMessage());
            throw new SQLException(e);
        }
    }

    /**
     * Создаёт групповой чат.
     * @param name название группы
     * @param creatorId ID создателя (добавляется как участник)
     */
    public Chat createGroup(String name, Long creatorId) throws SQLException {
        try {
            return dao.createGroup(name, creatorId);
        } catch (SQLException e) {
            log.error("Failed to create group {}. {}", name, e.getMessage());
            throw new SQLException(e);
        }
    }

    /**
     * Добавляет участника в чат.
     */
    public void addParticipant(Long chatId, Long userId) throws SQLException {
        try {
            dao.addParticipant(chatId, userId);
        } catch (SQLException e) {
            log.error("Failed to add participant {} to chat {}. {}", userId, chatId, e.getMessage());
            throw new SQLException(e);
        }
    }

    /**
     * Проверяет, является ли пользователь участником чата.
     */
    public boolean isParticipant(Long chatId, Long userId) throws SQLException {
        try {
            return dao.isParticipant(chatId, userId);
        } catch (SQLException e) {
            log.error("Error checking if participant is part of chat {}: {}", chatId, e.getMessage());
            throw new SQLException(e);
        }
    }

    /**
     * Для приватного чата возвращает ID второго участника.
     */
    public Long getSecondUserId(Long chatId, Long userId) throws SQLException {
        try {
            return dao.getSecondUserId(chatId, userId);
        } catch (SQLException e) {
            log.error("Failed to get participant {} from chat {}. {}", userId, chatId, e.getMessage());
            throw new SQLException(e);
        }
    }

    /**
     * Возвращает список чатов, в которых участвует пользователь.
     */
    public List<Chat> findChatsForUser(long userId) throws SQLException {
        try {
            return dao.findChatsForUser(userId);
        } catch (SQLException e) {
            log.error("Failed to load chats from DB", e);
            throw new SQLException(e);
        }
    }

    /**
     * Возвращает все чаты из БД.
     */
    public List<Chat> findAll() throws SQLException {
        try {
            return dao.findAll();
        } catch (SQLException e) {
            log.error("Failed to load chats from DB", e);
            throw new SQLException(e);
        }
    }

    /**
     * Возвращает список ID всех участников чата.
     */
    public List<Long> getParticipants(Long chatId) throws SQLException {
        try {
            return dao.getParticipants(chatId);
        } catch (SQLException e) {
            log.error("Failed to load group participants from DB. {}", e.getMessage());
            throw new SQLException(e);
        }
    }
}
