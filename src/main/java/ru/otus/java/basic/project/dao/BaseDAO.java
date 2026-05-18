package ru.otus.java.basic.project.dao;

import java.sql.SQLException;
import java.util.List;
import java.util.Optional;

/**
 * Базовый интерфейс DAO для всех сущностей.
 * Определяет стандартные операции: поиск по ID, получение всех записей, сохранение.
 *
 * @param <T> тип сущности, с которой работает DAO
 */
public interface BaseDAO<T> {
    /**
     * Находит сущность по её id
     *
     * @param id идентификатор сущности
     * @return Optional с найденной сущностью или пустой Optional, если записи нет
     * @throws SQLException при ошибках выполнения SQL-запроса
     */
    Optional<T> findById(Long id) throws SQLException;

    /**
     * Возвращает список всех сущностей данного типа.
     *
     * @return список всех сущностей (может быть пустым, но не null)
     * @throws SQLException при ошибках выполнения SQL-запроса
     */
    List<T> findAll() throws SQLException;

    /**
     * Сохраняет сущность в базе данных (вставка или обновление).
     *
     * @param t сохраняемая сущность
     * @return сохранённая сущность (с заполненным сгенерированным ID, если применимо)
     * @throws SQLException при ошибках выполнения SQL-запроса
     */
    T save(T t) throws SQLException;

}
