package ru.otus.java.basic.project;

import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.flywaydb.core.Flyway;
import org.flywaydb.core.api.FlywayException;
import ru.otus.java.basic.project.datasources.ChatCache;
import ru.otus.java.basic.project.datasources.MessageCache;
import ru.otus.java.basic.project.datasources.*;
import ru.otus.java.basic.project.entities.Chat;
import ru.otus.java.basic.project.entities.Message;
import ru.otus.java.basic.project.initAppConfiguration.AppPropertiesConfig;
import ru.otus.java.basic.project.initAppConfiguration.MigrationConfig;
import ru.otus.java.basic.project.services.ChatService;
import ru.otus.java.basic.project.services.MessageService;
import ru.otus.java.basic.project.services.UserService;

import java.io.Flushable;
import java.io.IOException;
import java.net.ServerSocket;
import java.net.Socket;
import java.sql.SQLException;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.ThreadFactory;
import java.util.concurrent.TimeUnit;

public class HttpServer {
    private final int PORT = AppPropertiesConfig.getInt("server.port", 8081);
    private final DataSourcePool pool;
    private final ExecutorService executor;
    private final SessionManager sessionManager;
    private final LongPollingQueue longPollingQueue;
    private final UserService userService;
    private final Dispatcher dispatcher;
    private final ChatService chatService;
    private final MessageService messageService;
    private final ChatCache chatCache;
    private final MessageCache messageCache;

    private volatile boolean running = true;

    private static final Logger log = LogManager.getLogger(HttpServer.class);

    /**
     * Основной класс HTTP-сервера. Создаёт пул соединений, кэши, диспетчер,
     * запускает серверный сокет и обрабатывает входящие подключения в пуле потоков.
     */
    public HttpServer() {
        pool = new DataSourcePool();
        initializeMigrationService();
        executor = Executors.newFixedThreadPool(AppPropertiesConfig.getInt(
                "server.pool.max", 50), threadFactory());
        this.sessionManager = new SessionManager();
        this.chatService = new ChatService(pool);
        this.chatCache = new ChatCache(chatService);
        this.messageCache = new MessageCache();
        this.longPollingQueue = new LongPollingQueue(messageCache);
        this.userService = new UserService(pool);
        this.messageService = new MessageService(pool);
        this.dispatcher = new Dispatcher(longPollingQueue, sessionManager, userService,
                chatService, messageCache, messageService, chatCache);

        initializeMessageCache();
    }

    /**
     * Инициализирует и запускает сервис миграции (реализован Flyway)
     */
    private void initializeMigrationService(){
        try{
            Flyway.configure()
                    .dataSource(pool.getDataSource())
                    .placeholders(MigrationConfig.getPlaceholders())
                    .locations(MigrationConfig.getLocations())
                    .load().migrate();
        } catch (FlywayException e) {
            log.error("Failed to create table(s) in DB.", e);
            throw new RuntimeException(e);
        }
    }

    /**
     * Инициализирует кэш сообщений: для каждого чата загружает последнее заданное в
     * настройках количества сообщений.
     */
    private void initializeMessageCache() {
        try {
            for (Chat chat : chatCache.getAllChats()) {
                List<Message> lastMessages = messageService.findSeveralLast(chat.getId(), 100);
                messageCache.initChat(chat.getId(), lastMessages);
            }
            log.info("Message cache initialized for {} chats", chatCache.getAllChats().size());
        } catch (SQLException e) {
            log.error("Failed to initialize message cache", e);
        }
    }

    public Dispatcher getDispatcher() {
        return dispatcher;
    }

    /**
     * Запускает сервер: открывает ServerSocket, принимает подключения и передаёт их в пул потоков.
     */
    public void start() {
        try (ServerSocket serverSocket = new ServerSocket(PORT)) {
            log.info("Server started on port {}", PORT);

            while (running) {
                Socket clientSocket = serverSocket.accept();
                log.debug("Accepted connection from {}", clientSocket.getInetAddress().getHostName());
                executor.submit(new RequestHandler(clientSocket, this));
            }
        } catch (IOException e) {
            log.error("Failed to start http server. {}", e.getMessage());
            throw new RuntimeException("Failed to start http server.", e);
        } finally {
            closeResources();
        }
    }

    /**
     * Фабрика потоков с именем и обработчиком непойманных исключений.
     */
    private ThreadFactory threadFactory() {
        return r -> {
            Thread t = new Thread(r);
            t.setName("HttpServer-Thread-" + t.getName());
            t.setUncaughtExceptionHandler((thread, e) -> {
                log.error("Uncaught exception in HttpServer-Thread-{}, {}",
                        thread.getName(), e);
            });
            return t;
        };
    }

    /**
     * Закрывает соединение с БД и останавливает пулы потоков.
     */
    private void closeResources() {
        try {
            shutdown();
            longPollingQueue.shutdown();
            sessionManager.shutdown();
            pool.closeConnection();
        } catch (SQLException e) {
            log.error("Failed to close connection. {}", e.getMessage());
        }
    }

    /**
     * Корректно завершает работу пула:
     * shutdown() запрещает прием новых задач, но дает время запущенным задачам завершиться.
     * awaitTermination() ожидает окончания всех задач или истечения таймаута.
     * Если таймаут истек, shutdownNow() пытается принудительно остановить оставшиеся задачи.
     * При прерывании текущего потока во время ожидания также вызывается shutdownNow()
     * и восстанавливается статус прерывания.
     */
    private void shutdown() {
        executor.shutdown();
        try {
            if (!executor.awaitTermination(3, TimeUnit.SECONDS)) {
                List<Runnable> tasksInTry = executor.shutdownNow();
                log.info("{} tasks were interrupted in try", tasksInTry.size());
            }
        } catch (InterruptedException e) {
            List<Runnable> tasksInCatch = executor.shutdownNow();
            log.info("{} tasks were interrupted in catch", tasksInCatch.size());
            Thread.currentThread().interrupt();
        }
    }
}
