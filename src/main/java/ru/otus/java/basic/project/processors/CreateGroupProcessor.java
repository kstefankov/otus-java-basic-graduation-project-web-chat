package ru.otus.java.basic.project.processors;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import ru.otus.java.basic.project.*;
import ru.otus.java.basic.project.dto.CreateGroupRequestDTO;
import ru.otus.java.basic.project.dto.CreateGroupResponseDTO;
import ru.otus.java.basic.project.datasources.ChatCache;
import ru.otus.java.basic.project.entities.Chat;
import ru.otus.java.basic.project.services.ChatService;
import ru.otus.java.basic.project.services.MessageService;
import ru.otus.java.basic.project.services.UserService;

import java.io.OutputStream;
import java.sql.SQLException;

/**
 * Процессор создания группового чата (POST /chats/create).
 * Создаёт группу, добавляет создателя и указанных участников, уведомляет новых участников через long polling.
 */
public class CreateGroupProcessor extends AuthenticationProcessor implements PostProcessor {
    private final SessionManager sessionManager;
    private final ChatService chatService;
    private final ChatCache chatCache;
    private final UserService userService;
    private final MessageService messageService;
    private final LongPollingQueue queue;

    private static final ObjectMapper mapper = new ObjectMapper();
    private static final Logger log = LogManager.getLogger(CreateGroupProcessor.class);

    public CreateGroupProcessor(SessionManager sessionManager, ChatService chatService,
                                ChatCache chatCache, UserService userService, MessageService messageService,
                                LongPollingQueue queue) {
        this.sessionManager = sessionManager;
        this.chatService = chatService;
        this.chatCache = chatCache;
        this.userService = userService;
        this.messageService = messageService;
        this.queue = queue;
    }

    @Override
    public void handle(RequestParser requestParser, OutputStream out) throws Exception {
        SessionManager.UserSession session = authenticate(requestParser, sessionManager);

        CreateGroupRequestDTO request = mapper.readValue(requestParser.getBody(), CreateGroupRequestDTO.class);
        log.debug("Request for a group creation: {} by user {} with participants: {}",
                request.getGroupName(), session.getUserId(), request.getParticipants());

        request.validate();

        Chat chat = chatService.createGroup(request.getGroupName(), session.getUserId());
        if (request.getParticipants() != null) {
            for (Long participantId : request.getParticipants()) {
                if (participantId == null || participantId <= 0) {
                    log.debug("Group creation. Skipping invalid participant ID: {}", participantId);
                    continue;
                }
                if (userService.findById(participantId) == null) {
                    log.debug("Group creation. Participant ID {} does not exist in DB", participantId);
                    continue;
                }
                if (participantId.equals(session.getUserId())) {
                    continue;
                }
                try {
                    chatService.addParticipant(chat.getId(), participantId);
                    queue.notifyUserAboutNewChat(participantId, session.getUserId(),
                            sessionManager, messageService);
                } catch (SQLException e) {
                    log.error("Failed to add participant {} to group {}: {}",
                            participantId, chat.getId(), e.getMessage());
                }
            }
        }
        chatCache.putChat(chat);
        ResponseWriter.sendJson(out, 201, new CreateGroupResponseDTO(true, chat.getId()));
    }
}
