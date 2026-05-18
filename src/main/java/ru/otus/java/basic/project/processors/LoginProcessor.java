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
 * Процессор аутентификации (логин): POST /login.
 * Проверяет учётные данные и возвращает токен сессии.
 */
public class LoginProcessor implements PostProcessor {
    private final UserService userService;
    private final SessionManager sessionManager;

    private static final ObjectMapper mapper = new ObjectMapper();

    public LoginProcessor(UserService userService, SessionManager sessionManager) {
        this.userService = userService;
        this.sessionManager = sessionManager;
    }

    @Override
    public void handle(RequestParser requestParser, OutputStream out) throws Exception {
        CredentialsRequestDTO credentials = mapper.readValue(requestParser.getBody(), CredentialsRequestDTO.class);
        credentials.validate();

        User foundUser = userService.findByNameAndPassword(credentials);
        if (foundUser == null) {
            throw new BadRequestException("Invalid nickname or password");
        }

        SessionManager.UserSession session = sessionManager.createSession(
                foundUser.getId(), foundUser.getNickname(), foundUser.getRole());

        ResponseWriter.sendJson(out, 200, new LogRegResponseDTO(true,
                foundUser.getId(), foundUser.getNickname(),
                foundUser.getRole(), session.getToken()));
    }
}
