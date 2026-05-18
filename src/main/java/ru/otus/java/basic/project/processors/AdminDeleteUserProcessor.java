package ru.otus.java.basic.project.processors;

import ru.otus.java.basic.project.exceptions.BadRequestException;
import ru.otus.java.basic.project.exceptions.ForbiddenException;
import ru.otus.java.basic.project.exceptions.NotFoundException;
import ru.otus.java.basic.project.RequestParser;
import ru.otus.java.basic.project.ResponseWriter;
import ru.otus.java.basic.project.SessionManager;
import ru.otus.java.basic.project.datasources.ChatCache;
import ru.otus.java.basic.project.datasources.MessageCache;
import ru.otus.java.basic.project.entities.Chat;
import ru.otus.java.basic.project.entities.User;
import ru.otus.java.basic.project.enums.Roles;
import ru.otus.java.basic.project.services.ChatService;
import ru.otus.java.basic.project.services.UserService;

import java.io.OutputStream;
import java.util.List;

/**
 * Процессор для удаления пользователя администратором (DELETE /admin/users/).
 * Требует прав ADMIN. Удаляет пользователя из БД, его сообщения из кэша, инвалидирует сессию и чистит кэш чатов.
 */
public class AdminDeleteUserProcessor extends AuthenticationProcessor implements DeleteProcessor {
    private final UserService userService;
    private final ChatService chatService;
    private final SessionManager sessionManager;
    private final MessageCache messageCache;
    private final ChatCache chatCache;

    public AdminDeleteUserProcessor(UserService userService, ChatService chatService,
                                    SessionManager sessionManager, MessageCache messageCache,
                                    ChatCache chatCache) {
        this.userService = userService;
        this.chatService = chatService;
        this.sessionManager = sessionManager;
        this.messageCache = messageCache;
        this.chatCache = chatCache;
    }

    /**
     * Обрабатывает запрос: аутентифицирует, проверяет роль ADMIN, удаляет пользователя и связанные данные.
     * @param parser разобранный запрос
     * @param out выходной поток для ответа
     */
    @Override
    public void handle(RequestParser parser, OutputStream out) throws Exception {
        SessionManager.UserSession session = authenticate(parser, sessionManager);

        if (session.getRole() != Roles.ADMIN) {
            throw new ForbiddenException("Only Admin Authorized fot the action");
        }

        String nickname = parser.getNickname();
        if (nickname == null || nickname.isBlank()) {
            throw new BadRequestException("Nickname is required in URL");
        }

        User user = userService.findByName(nickname);
        if (user == null) {
            throw new NotFoundException();
        }

        List<Chat> participatedChats = chatService.findChatsForUser(user.getId());

        userService.deleteById(user.getId());
        messageCache.removeMessagesByUserId(user.getId());
        sessionManager.invalidateByNickname(nickname);

        for (Chat chat : participatedChats) {
            chatCache.remove(chat.getId());
        }

        ResponseWriter.sendEmpty(out, 204);
    }
}
