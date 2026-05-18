package ru.otus.java.basic.project.processors;

import ru.otus.java.basic.project.exceptions.NotFoundException;
import ru.otus.java.basic.project.RequestParser;

import java.io.OutputStream;

/**
 * Процессор по умолчанию для необработанных маршрутов.
 * Всегда выбрасывает NotFoundException (404).
 */
public class DefaultProcessor implements Processor {

    @Override
    public void handle(RequestParser requestParser, OutputStream out) throws Exception {
        throw new NotFoundException();
    }
}
