package ru.otus.java.basic.project.processors;

import ru.otus.java.basic.project.RequestParser;

import java.io.OutputStream;

/**
 * Базовый интерфейс всех процессоров. Каждый процессор должен реализовать метод handle,
 * который выполняет логику обработки HTTP-запроса и формирования ответа.
 */
public interface Processor {

    /**
     * Обрабатывает HTTP-запрос и записывает ответ в выходной поток.
     * @param requestParser разобранный запрос
     * @param out поток для записи ответа
     * @throws Exception при ошибках обработки
     */
    void handle(RequestParser requestParser, OutputStream out) throws Exception;
}
