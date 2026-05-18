package ru.otus.java.basic.project.processors;

import com.fasterxml.jackson.databind.ObjectMapper;
import ru.otus.java.basic.project.*;
import ru.otus.java.basic.project.dto.KickRequestDTO;
import ru.otus.java.basic.project.entities.User;
import ru.otus.java.basic.project.enums.Roles;
import ru.otus.java.basic.project.services.UserService;

import java.io.IOException;
import java.io.OutputStream;

/**
 * Процессор для принудительного выхода (kick) пользователя администратором (POST /admin/kick).
 * Инвалидирует сессию и уведомляет long-polling очередь о необходимости закрыть соединение.
 */
public class AdminKickProcessor extends AuthenticationProcessor implements PostProcessor {
    private final SessionManager sessionManager;
    private final UserService userService;
    private final LongPollingQueue queue;

    private static final ObjectMapper mapper = new ObjectMapper();

    public AdminKickProcessor(SessionManager sessionManager, UserService userService, LongPollingQueue queue) {
        this.sessionManager = sessionManager;
        this.userService = userService;
        this.queue = queue;
    }

    @Override
    public void handle(RequestParser requestParser, OutputStream out) throws IOException {
        SessionManager.UserSession session = authenticate(requestParser, sessionManager);
        if (session == null) {
            return;
        }

        if (session.getRole() != Roles.ADMIN) {
            ResponseWriter.sendError(out, 400, "Only Admin Authorized fot the action");
            return;
        }
        KickRequestDTO request = mapper.readValue(requestParser.getBody(), KickRequestDTO.class);
        if (request.getNickname() == null || request.getNickname().isBlank()) {
            ResponseWriter.sendError(out, 400, "Invalid request");
            return;
        }

        Long kickedUserId = null;
        User user = userService.findByName(request.getNickname());
        if (user != null) {
            kickedUserId = user.getId();
        }

        if (kickedUserId != null) {
            queue.kickUser(kickedUserId);
        }

        sessionManager.invalidateByNickname(request.getNickname());
        ResponseWriter.sendEmpty(out, 200);
    }
}
