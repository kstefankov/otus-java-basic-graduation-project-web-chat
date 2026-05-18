package ru.otus.java.basic.project.dto;

import java.util.List;

/**
 * Обобщённый DTO для ответа со списком объектов (пользователей, участников и т.д.).
 * @param <T> тип элементов списка
 */
public class UserListResponseDTO<T> {
    private List<T> list;

    public UserListResponseDTO() {
    }

    public UserListResponseDTO(List<T> list) {
        this.list = list;
    }

    public List<T> getList() {
        return list;
    }

    public void setList(List<T> list) {
        this.list = list;
    }
}
