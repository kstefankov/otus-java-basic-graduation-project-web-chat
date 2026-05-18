package ru.otus.java.basic.project.processors;

import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import ru.otus.java.basic.project.exceptions.BadRequestException;
import ru.otus.java.basic.project.exceptions.ForbiddenException;
import ru.otus.java.basic.project.exceptions.NotFoundException;
import ru.otus.java.basic.project.dto.ParticipantDTO;
import ru.otus.java.basic.project.dto.UserListResponseDTO;
import ru.otus.java.basic.project.RequestParser;
import ru.otus.java.basic.project.ResponseWriter;
import ru.otus.java.basic.project.SessionManager;
import ru.otus.java.basic.project.entities.Chat;
import ru.otus.java.basic.project.entities.User;
import ru.otus.java.basic.project.enums.ChatType;
import ru.otus.java.basic.project.services.ChatService;
import ru.otus.java.basic.project.services.UserService;

import java.io.OutputStream;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Процессор для получения списка участников чата (GET /chats/{id}/participants).
 * Доступен только для участников чата.
 * Ответ формируется в зависимости от типа чата
 */
public class ChatParticipantsProcessor extends AuthenticationProcessor implements GetProcessor {
    private final SessionManager sessionManager;
    private final ChatService chatService;
    private final UserService userService;

    private static final Logger log = LogManager.getLogger(ChatParticipantsProcessor.class);

    public ChatParticipantsProcessor(SessionManager sessionManager, ChatService chatService, UserService userService) {
        this.sessionManager = sessionManager;
        this.chatService = chatService;
        this.userService = userService;
    }

    @Override
    public void handle(RequestParser requestParser, OutputStream out) throws Exception {
        SessionManager.UserSession session = authenticate(requestParser, sessionManager);

        Long chatId = requestParser.getChatId();
        if (chatId == null) {
            throw new BadRequestException("Invalid chat ID in URL");
        }
        Chat chat = chatService.findById(chatId);
        if (chat == null) {
            throw new NotFoundException();
        }

        if (!chatService.isParticipant(chatId, session.getUserId())) {
            throw new ForbiddenException();
        }
        List<ParticipantDTO> participants = new ArrayList<>();
        if (chat.getType() == ChatType.PRIVATE) {
            participants.add(new ParticipantDTO(session.getNickname(), session.getUserId()));
            Long secondUserId = chatService.getSecondUserId(chatId, session.getUserId());
            if (secondUserId != null) {
            User secondUser = userService.findById(secondUserId);
            if (secondUser != null) {
                participants.add(new ParticipantDTO(secondUser.getNickname(), secondUser.getId()));
            } else {
                log.debug("User {} not found for private chat {}, skipping", secondUserId, chatId);
            }
        }else {
                log.debug("Second participant not found for private chat {}", chatId);
            }
        } else if (chat.getType() == ChatType.GROUP) {
            List<Long> userIds = chatService.getParticipants(chatId);
            if (!userIds.isEmpty()) {
                for (Long userId : userIds) {
                    User u = userService.findById(userId);
                    if (u != null) {
                        participants.add(new ParticipantDTO(u.getNickname(), u.getId()));
                    }

                }
            }
        } else if (chat.getType() == ChatType.BROADCAST) {
            participants = Collections.emptyList();
        } else {
            throw new BadRequestException();
        }
        ResponseWriter.sendJson(out, 200, new UserListResponseDTO<>(participants));
    }
}
