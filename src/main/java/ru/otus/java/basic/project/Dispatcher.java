package ru.otus.java.basic.project;

import ru.otus.java.basic.project.datasources.ChatCache;
import ru.otus.java.basic.project.datasources.MessageCache;
import ru.otus.java.basic.project.initAppConfiguration.AppPropertiesConfig;
import ru.otus.java.basic.project.processors.*;
import ru.otus.java.basic.project.enums.HttpMethods;
import ru.otus.java.basic.project.services.ChatService;
import ru.otus.java.basic.project.services.MessageService;
import ru.otus.java.basic.project.services.UserService;

import java.util.HashMap;
import java.util.Map;


public class Dispatcher {
    private final Map<String, GetProcessor> getProcessors;
    private final Map<String, PostProcessor> postProcessors;
    private final Map<String, DeleteProcessor> deleteProcessors;
    private final DefaultProcessor defaultProcessor;
    private final LongPollingQueue queue;
    private final SessionManager sessionManager;
    private final UserService userService;
    private final ChatService chatService;
    private final MessageCache messageCache;
    private final MessageService messageService;
    private final ChatCache chatCache;
    private final String PREFIX = AppPropertiesConfig.get("web.prefix.common");

    /**
     * Диспетчер запросов: сопоставляет URI и HTTP-метод с соответствующим процессором.
     * Поддерживает статические маршруты (точное совпадение) и параметризованные (например, /chats/{id}/participants).
     * Для всех запросов оборачивает процессор в GlobalProcessor для перехвата исключений.
     */
    public Dispatcher(LongPollingQueue queue, SessionManager sessionManager,
                      UserService userService, ChatService chatService, MessageCache messageCache,
                      MessageService messageService, ChatCache chatCache) {
        this.getProcessors = new HashMap<>();
        this.postProcessors = new HashMap<>();
        this.deleteProcessors = new HashMap<>();
        this.queue = queue;
        this.sessionManager = sessionManager;
        this.userService = userService;
        this.chatService = chatService;
        this.messageCache = messageCache;
        this.messageService = messageService;
        this.chatCache = chatCache;
        this.defaultProcessor = new DefaultProcessor();
        registerProcessors();
    }

    /**
     * Регистрирует все маршруты и их процессоры.
     */
    private void registerProcessors() {
        //GET
        getProcessors.put("/", new PageLoader());
        getProcessors.put(PREFIX + "/messages", new MessageProcessor(queue, sessionManager,
                messageCache, chatService, chatCache));
        getProcessors.put(PREFIX + "/chats", new ChatProcessor(sessionManager, chatService));
        getProcessors.put(PREFIX + "/users", new UsersProcessor(sessionManager));
        getProcessors.put(PREFIX + "/chats/{id}/participants", new ChatParticipantsProcessor(
                sessionManager, chatService, userService));

        //POST
        postProcessors.put(PREFIX + "/login", new LoginProcessor(userService, sessionManager));
        postProcessors.put(PREFIX + "/register", new RegisterProcessor(userService, sessionManager));
        postProcessors.put(PREFIX + "/send", new SendMessageProcessor(queue, sessionManager,
                messageService, messageCache, chatCache, chatService, userService));
        postProcessors.put(PREFIX + "/logout", new LogoutProcessor(sessionManager));
        postProcessors.put(PREFIX + "/chats/create", new CreateGroupProcessor(sessionManager, chatService, chatCache, userService, messageService, queue));
        postProcessors.put(PREFIX + "/admin/kick", new AdminKickProcessor(sessionManager, userService, queue));

        //DELETE
        deleteProcessors.put(PREFIX + "/admin/users/", new AdminDeleteUserProcessor(userService, chatService, sessionManager, messageCache, chatCache));
    }

    /**
     * Возвращает процессор для заданного запроса (обёрнутый в GlobalProcessor).
     * Поддерживает динамическое извлечение chatId из URL вида /chats/{id}/participants.
     * @param parser разобранный запрос
     * @return процессор для обработки
     */
    public Processor getProcessor(RequestParser parser) {
        String uri = parser.getUri().toLowerCase();
        HttpMethods httpMethod = parser.getMethod();
        Processor performer = null;
        if (httpMethod == HttpMethods.GET) {
            performer = getProcessors.get(uri);
            if (performer != null) {
                return new GlobalProcessor(performer);
            }
            if (uri.startsWith(PREFIX + "/chats/") && uri.endsWith("/participants")) {
                performer = getProcessors.get(PREFIX + "/chats/{id}/participants");
                return new GlobalProcessor(performer);
            }
            return new GlobalProcessor(defaultProcessor);
        }
        if (httpMethod == HttpMethods.POST) {
            performer = postProcessors.get(uri);
            if (performer != null) {
                return new GlobalProcessor(postProcessors.get(uri));
            }
            return new GlobalProcessor(defaultProcessor);
        }
        if (httpMethod == HttpMethods.DELETE) {
            if (uri.startsWith(PREFIX + "/admin/users/")) {
                performer = deleteProcessors.get(PREFIX + "/admin/users/");
                return new GlobalProcessor(performer);
            }
            return new GlobalProcessor(defaultProcessor);
        }
        return new GlobalProcessor(defaultProcessor);
    }
}
