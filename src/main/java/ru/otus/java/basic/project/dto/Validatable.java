package ru.otus.java.basic.project.dto;

import ru.otus.java.basic.project.exceptions.BadRequestException;

/**
 * Интерфейс для DTO, которые могут быть валидированы перед обработкой.
 * Реализующие классы должны проверять корректность своих полей.
 */
public interface Validatable {
    void validate() throws BadRequestException;
}
