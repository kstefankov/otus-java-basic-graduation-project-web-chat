package ru.otus.java.basic.project.processors;

import com.fasterxml.jackson.databind.ObjectMapper;
import ru.otus.java.basic.project.exceptions.BadRequestException;
import ru.otus.java.basic.project.dto.CredentialsRequestDTO;
import ru.otus.java.basic.project.dto.LogRegResponseDTO;
import ru.otus.java.basic.project.RequestParser;
import ru.otus.java.basic.project.ResponseWriter;
import ru.otus.java.basic.project.SessionManager;
import ru.otus.java.basic.project.entities.User;
import ru.otus.java.basic.project.services.UserService;

import java.io.OutputStream;

/**
 * Процессор регистрации нового пользователя (POST /register).
 * Проверяет уникальность nickname, создаёт пользователя и сразу выдаёт токен сессии.
 */
public class RegisterProcessor implements PostProcessor {
    private final UserService userService;
    private final SessionManager sessionManager;

    private static final ObjectMapper mapper = new ObjectMapper();


    public RegisterProcessor(UserService userService, SessionManager sessionManager) {
        this.userService = userService;
        this.sessionManager = sessionManager;
    }

    @Override
    public void handle(RequestParser requestParser, OutputStream out) throws Exception {
        CredentialsRequestDTO credentials = mapper.readValue(requestParser.getBody(), CredentialsRequestDTO.class);
        credentials.validate();

        if (userService.findByName(credentials.getNickname()) != null) {
            throw new BadRequestException("Registration failed (user exists)");
        }

        User user = userService.save(credentials);
        if (user == null) {
            throw new BadRequestException("Registration failed (user exists)");
        }
        SessionManager.UserSession session = sessionManager.createSession(
                user.getId(), user.getNickname(), user.getRole());
        ResponseWriter.sendJson(out, 201, new LogRegResponseDTO(true,
                user.getId(), user.getNickname(), user.getRole(), session.getToken()));
    }
}
