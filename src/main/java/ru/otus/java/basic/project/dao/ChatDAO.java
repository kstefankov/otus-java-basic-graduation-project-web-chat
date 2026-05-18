package ru.otus.java.basic.project.dao;

import ru.otus.java.basic.project.entities.Chat;

import java.sql.SQLException;
import java.util.List;

/**
 * DAO интерфейс для работы с чатами.
 * Расширяет базовый интерфейс и добавляет специфичные для чатов методы.
 */
public interface ChatDAO extends BaseDAO<Chat> {

    /**
     * Создаёт приватный чат между двумя пользователями.
     * Если чат уже существует, возвращает существующий.
     *
     * @param user1 - id первого пользователя
     * @param user2 - id второго пользователя
     * @return созданный или существующий приватный чат
     * @throws SQLException при ошибках БД или невозможности создать чат
     */
    Chat createPrivate(Long user1, Long user2) throws SQLException;

    /**
     * Находит идентификатор приватного чата между двумя пользователями.
     *
     * @param user1  id первого пользователя
     * @param user2  id второго пользователя
     * @return ID чата или null, если чат не найден
     * @throws SQLException при ошибках выполнения запроса
     */
    Long findPrivateChatBetween(Long user1, Long user2) throws SQLException;

    /**
     * Создаёт групповой чат с указанным именем.
     *
     * @param name      название группы
     * @param creatorId идентификатор создателя (автоматически добавляется в участники чата)
     * @return созданный групповой чат
     * @throws SQLException при ошибках БД
     */
    Chat createGroup(String name, Long creatorId) throws SQLException;

    /**
     * Проверяет, является ли пользователь участником указанного чата.
     *
     * @param chatId идентификатор чата
     * @param userId идентификатор пользователя
     * @return true, если пользователь участвует в чате, иначе false
     * @throws SQLException при ошибках БД
     */
    boolean isParticipant(Long chatId, Long userId) throws SQLException;

    /**
     * Для приватного чата возвращает идентификатор второго участника.
     *
     * @param chatId идентификатор приватного чата
     * @param userId идентификатор одного из участников
     * @return id второго участника или null, если чат не приватный или участник не найден
     * @throws SQLException при ошибках БД или если чат не приватный
     */
    Long getSecondUserId(Long chatId, Long userId) throws SQLException;

    /**
     * Возвращает список чатов, в которых участвует пользователь.
     *
     * @param userId идентификатор пользователя
     * @return список чатов (включая системный broadcast-чат, если он существует)
     * @throws SQLException при ошибках БД
     */
    List<Chat> findChatsForUser(Long userId) throws SQLException;

    /**
     * Добавляет участника в чат.
     *
     * @param chatId идентификатор чата
     * @param userId идентификатор пользователя
     * @throws SQLException при ошибках БД
     */
    void addParticipant(Long chatId, Long userId) throws SQLException;

    /**
     * Возвращает список идентификаторов всех участников чата.
     *
     * @param chatId идентификатор чата
     * @return список ID участников
     * @throws SQLException при ошибках БД
     */
    List<Long> getParticipants(Long chatId) throws SQLException;
}
