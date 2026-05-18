package ru.otus.java.basic.project.dto;

import ru.otus.java.basic.project.exceptions.BadRequestException;

import java.util.List;

/**
 * Запрос на создание группового чата.
 */
public class CreateGroupRequestDTO implements Validatable {
    private String groupName;
    private List<Long> participants;

    public CreateGroupRequestDTO() {
    }

    public CreateGroupRequestDTO(String groupName, List<Long> participants) {
        if (groupName != null) {
            this.groupName = groupName.trim();
        }
        this.participants = participants;
    }

    public String getGroupName() {
        return groupName;
    }

    public void setGroupName(String groupName) {
        if (groupName != null) {
            this.groupName = groupName.trim();
        }
    }

    public List<Long> getParticipants() {
        return participants;
    }

    public void setParticipants(List<Long> participants) {
        this.participants = participants;
    }

    @Override
    public void validate() throws BadRequestException {
        if (groupName == null || groupName.isBlank()) {
            throw new BadRequestException("Group name required");
        }
    }
}
