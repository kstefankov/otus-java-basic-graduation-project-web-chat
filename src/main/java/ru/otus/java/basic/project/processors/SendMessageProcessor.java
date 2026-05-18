package ru.otus.java.basic.project.processors;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import ru.otus.java.basic.project.*;
import ru.otus.java.basic.project.exceptions.BadRequestException;
import ru.otus.java.basic.project.exceptions.ForbiddenException;
import ru.otus.java.basic.project.dto.MessageDTO;
import ru.otus.java.basic.project.dto.RequestDTO;
import ru.otus.java.basic.project.dto.ResponseDTO;
import ru.otus.java.basic.project.datasources.ChatCache;
import ru.otus.java.basic.project.datasources.MessageCache;
import ru.otus.java.basic.project.entities.Chat;
import ru.otus.java.basic.project.entities.Message;
import ru.otus.java.basic.project.enums.ChatType;
import ru.otus.java.basic.project.enums.Roles;
import ru.otus.java.basic.project.services.ChatService;
import ru.otus.java.basic.project.services.MessageService;
import ru.otus.java.basic.project.services.UserService;

import java.io.OutputStream;

/**
 * Процессор отправки сообщения (POST /send).
 * Поддерживает отправку текста в существующий чат, а также создание приватного чата (если передан recipientId и нет контента).
 */
public class SendMessageProcessor extends AuthenticationProcessor implements PostProcessor {
    private static final Logger log = LoggerFactory.getLogger(SendMessageProcessor.class);
    private final LongPollingQueue queue;
    private final SessionManager sessionManager;
    private final MessageService messageService;
    private final MessageCache messageCache;
    private final ChatCache chatCache;
    private final ChatService chatService;
    private final UserService userService;
    private final ObjectMapper mapper = new ObjectMapper();

    public SendMessageProcessor(LongPollingQueue queue, SessionManager sessionManager,
                                MessageService messageService, MessageCache messageCache,
                                ChatCache chatCache, ChatService chatService, UserService userService) {
        this.queue = queue;
        this.sessionManager = sessionManager;
        this.messageService = messageService;
        this.messageCache = messageCache;
        this.chatCache = chatCache;
        this.chatService = chatService;
        this.userService = userService;
    }

    @Override
    public void handle(RequestParser requestParser, OutputStream out) throws Exception {
        SessionManager.UserSession session = authenticate(requestParser, sessionManager);

        RequestDTO request = mapper.readValue(requestParser.getBody(), RequestDTO.class);
        log.debug("Send message: chatId={}, recipientId={}, userId={}",
                request.getChatId(), request.getRecipientId(), session.getUserId());

        if (request.getContent() == null || request.getContent().isBlank()) {
            if (request.getChatId() == 0 && request.getRecipientId() != null) {
                Long existingChatId = chatService.findPrivateChatBetween(session.getUserId(), request.getRecipientId());
                Chat chat;
                if (existingChatId != null) {
                    chat = chatService.findById(existingChatId);
                } else {
                    chat = chatService.createPrivate(session.getUserId(), request.getRecipientId());
                    chatCache.putChat(chat);
                    queue.notifyUserAboutNewChat(request.getRecipientId(), session.getUserId(), sessionManager, messageService);
                }
                ResponseWriter.sendJson(out, 200, new ResponseDTO(true, chat.getId()));
                return;
            }
            throw new BadRequestException("Message content required");
        }

        Chat chat = chatCache.getChat(request.getChatId());
        if (chat == null && request.getRecipientId() != null) {
            if (request.getRecipientId() <= 0 || userService.findById(request.getRecipientId()) == null) {
                throw new BadRequestException("Invalid recipient id");
            }
            chat = chatService.createPrivate(session.getUserId(), request.getRecipientId());
            chatCache.putChat(chat);
        }
        if (chat == null) {
            throw new BadRequestException("Invalid chatId");
        }

        if (chat.getType() == ChatType.BROADCAST && session.getRole() != Roles.ADMIN) {
            throw new ForbiddenException();
        }
        if (!chatService.isParticipant(chat.getId(), session.getUserId())) {
            throw new ForbiddenException("Not a participant");
        }

        MessageDTO messageDTO = new MessageDTO(request.getChatId(), session.getUserId(),
                request.getContent());
        Message message = messageService.save(messageDTO);
        message.setNickname(session.getNickname());
        messageCache.add(message);
        queue.notifyWaitersAboutMessage(message);

        ResponseWriter.sendJson(out, 200, new ResponseDTO(true, message.getId()));
    }
}
