package ru.otus.java.basic.project.processors;

/**
 * Маркерный интерфейс для процессоров, реализующих long polling.
 * Используется в RequestHandler, чтобы не закрывать соединение после обработки.
 */
public interface LongPollProcessor extends Processor{
}
