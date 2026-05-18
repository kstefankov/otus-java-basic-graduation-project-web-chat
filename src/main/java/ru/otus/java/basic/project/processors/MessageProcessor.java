package ru.otus.java.basic.project.processors;

import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import ru.otus.java.basic.project.*;
import ru.otus.java.basic.project.exceptions.ForbiddenException;
import ru.otus.java.basic.project.exceptions.NotFoundException;
import ru.otus.java.basic.project.dto.LongPollResponseDTO;
import ru.otus.java.basic.project.datasources.ChatCache;
import ru.otus.java.basic.project.datasources.MessageCache;
import ru.otus.java.basic.project.entities.Chat;
import ru.otus.java.basic.project.entities.Message;
import ru.otus.java.basic.project.enums.ChatType;
import ru.otus.java.basic.project.services.ChatService;

import java.io.IOException;
import java.io.OutputStream;
import java.util.List;
import java.util.Map;

/**
 * Процессор для получения сообщений в режиме long polling (GET /messages).
 * Если есть новые сообщения с `id > lastId` – отправляет сразу; иначе ставит запрос в очередь ожидания.
 */
public class MessageProcessor extends AuthenticationProcessor implements GetProcessor, LongPollProcessor {
    private final LongPollingQueue queue;
    private final SessionManager sessionManager;
    private final MessageCache messageCache;
    private final ChatCache chatCache;
    private final ChatService chatService;

    private static final Logger log =  LogManager.getLogger(MessageProcessor.class);

    public MessageProcessor(LongPollingQueue longPollingQueue, SessionManager sessionManager,
                            MessageCache messageCache, ChatService chatService, ChatCache chatCache) {
        this.queue = longPollingQueue;
        this.sessionManager = sessionManager;
        this.messageCache = messageCache;
        this.chatService = chatService;
        this.chatCache = chatCache;
    }

    @Override
    public void handle(RequestParser requestParser, OutputStream out) throws Exception {
        SessionManager.UserSession session = authenticate(requestParser, sessionManager);

        Map<String, String> params = requestParser.getQueryParams();
        Long chatId = Long.parseLong(params.getOrDefault("chatId", "0"));
        Long lastId = Long.parseLong(params.getOrDefault("lastId", "0"));

        Chat chat = chatCache.getChat(chatId);
        if (chat == null) {
            out.close();
            throw new NotFoundException();
        }
        if (!chatService.isParticipant(chatId, session.getUserId()) &&
                chat.getType() != ChatType.BROADCAST) {
            out.close();
            throw new ForbiddenException();
        }

        List<Message> messages = messageCache.getMessagesForChat(chatId, lastId);
        if (!messages.isEmpty()) {
            ResponseWriter.sendJson(out, 200, new LongPollResponseDTO(messages));
            try {
                if (out != null) {
                    out.close();
                }
            } catch (IOException e) {
                log.trace("Ignored exception while closing stream: {}", e.getMessage());
            }
            try {
                if (requestParser.getSocket() != null && !requestParser.getSocket() .isClosed()) {
                    requestParser.getSocket().close();
                }
            } catch (IOException e) {
                log.trace("Ignored exception while closing socket for: {}", e.getMessage());
            }
            return;
        }

        UserWaitingConnection waiter = new UserWaitingConnection(session.getNickname(),
                session.getUserId(), chatId, lastId, out, queue, requestParser.getSocket());
        queue.addWaitingConnection(waiter);
    }
}
