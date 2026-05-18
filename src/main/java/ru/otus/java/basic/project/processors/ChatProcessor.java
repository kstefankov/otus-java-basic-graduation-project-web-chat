package ru.otus.java.basic.project.processors;

import ru.otus.java.basic.project.dto.ChatResponseDTO;
import ru.otus.java.basic.project.RequestParser;
import ru.otus.java.basic.project.ResponseWriter;
import ru.otus.java.basic.project.SessionManager;
import ru.otus.java.basic.project.entities.Chat;
import ru.otus.java.basic.project.services.ChatService;

import java.io.OutputStream;
import java.util.List;

/**
 * Процессор для получения списка чатов текущего пользователя (GET /chats).
 * Возвращает все чаты, в которых участвует пользователь, включая broadcast-чат.
 */
public class ChatProcessor extends AuthenticationProcessor implements GetProcessor {
    private final SessionManager sessionManager;
    private final ChatService chatService;

    public ChatProcessor(SessionManager sessionManager, ChatService chatService) {
        this.sessionManager = sessionManager;
        this.chatService = chatService;
    }

    @Override
    public void handle(RequestParser requestParser, OutputStream out) throws Exception {
        SessionManager.UserSession session = authenticate(requestParser, sessionManager);

        List<Chat> chats = chatService.findChatsForUser(session.getUserId());
        if (!chats.isEmpty()) {
            ResponseWriter.sendJson(out, 200, new ChatResponseDTO(chats));
        }
    }
}
