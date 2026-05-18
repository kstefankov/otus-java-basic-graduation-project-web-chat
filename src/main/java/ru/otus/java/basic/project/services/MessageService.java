package ru.otus.java.basic.project.services;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import ru.otus.java.basic.project.dao.MessageDAO;
import ru.otus.java.basic.project.dao.MessageDAO_Impl;
import ru.otus.java.basic.project.dto.MessageDTO;
import ru.otus.java.basic.project.datasources.DataSourcePool;
import ru.otus.java.basic.project.entities.Message;

import java.sql.SQLException;
import java.util.List;

/**
 * Сервис для работы с сообщениями.
 */
public class MessageService {
    private static final Logger log = LoggerFactory.getLogger(MessageService.class);
    private final MessageDAO dao;

    public MessageService(DataSourcePool pool) {
        this.dao = new MessageDAO_Impl(pool);
    }

    /**
     * Возвращает сообщения чата, id которых больше lastId (новые сообщения).
     */
    public List<Message> findAfter(Long chatId, Long lastId) throws SQLException {
        try {
            return this.dao.findAfter(chatId, lastId);
        } catch (SQLException e) {
            log.error("Error while getting messages from chat {} above Id {}. {}",
                    chatId, lastId, e.getMessage());
            throw new SQLException(e);
        }
    }

    /**
     * Возвращает последние limit сообщений чата.
     */
    public List<Message> findSeveralLast(Long chatId, int limit) throws SQLException {
        try {
            return this.dao.findSeveralLast(chatId, limit);
        } catch (SQLException e) {
            log.error("Error while getting list of messages of chatId {}. {}", chatId, e.getMessage());
            throw new SQLException(e);
        }
    }

    /**
     * Сохраняет сообщение (преобразуя MessageDTO в сущность).
     * @return сохранённое сообщение с заполненным id
     */
    public Message save(MessageDTO messageDTO) throws SQLException {
        try {
            return dao.save(messageDTO.convertToMessage());
        } catch (SQLException e) {
            log.error("Error while saving message", e);
            throw new SQLException(e);
        }
    }
}
