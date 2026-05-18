package ru.otus.java.basic.project.dao;

import ru.otus.java.basic.project.entities.Message;

import java.sql.SQLException;
import java.util.List;

/**
 * DAO интерфейс для работы с сообщениями.
 * Предоставляет методы для получения сообщений после определённого id и последних N сообщений.
 */
public interface MessageDAO extends BaseDAO<Message> {

    /**
     * Возвращает сообщения в чате, id которых больше переданного.
     *
     * @param chatId идентификатор чата
     * @param lastId нижняя граница (исключительно) – возвращаются сообщения с id > lastId
     * @return список новых сообщений (в хронологическом порядке)
     * @throws SQLException при ошибке SQL
     */
    List<Message> findAfter(Long chatId, Long lastId) throws SQLException;

    /**
     * Возвращает последние N сообщений чата (от новых к старым).
     *
     * @param chatId идентификатор чата
     * @param limit  максимальное количество сообщений
     * @return список сообщений в порядке возрастания id (от старых к новым)
     * @throws SQLException при ошибке SQL
     */
    List<Message> findSeveralLast(Long chatId, int limit) throws SQLException;

}
