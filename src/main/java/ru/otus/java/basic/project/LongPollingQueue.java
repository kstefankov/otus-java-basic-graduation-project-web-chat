package ru.otus.java.basic.project;

import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import ru.otus.java.basic.project.dto.MessageDTO;
import ru.otus.java.basic.project.datasources.MessageCache;
import ru.otus.java.basic.project.entities.Message;
import ru.otus.java.basic.project.enums.MessageType;
import ru.otus.java.basic.project.initAppConfiguration.AppPropertiesConfig;
import ru.otus.java.basic.project.services.MessageService;

import java.sql.SQLException;
import java.util.Collections;
import java.util.Iterator;
import java.util.List;
import java.util.Queue;
import java.util.concurrent.*;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * Очередь ожидающих long-poll соединений. При появлении новых сообщений уведомляет подходящих ожидающих клиентов.
 * Также обрабатывает таймауты ожидания и замену дублирующихся соединений.
 */
public class LongPollingQueue {
    private static final long INACTIVITY = AppPropertiesConfig.getLong(
            "long-poll.timeout.ms", 20000L);
    private static final Logger log = LogManager.getLogger(LongPollingQueue.class);

    private final Queue<UserWaitingConnection> queue = new ConcurrentLinkedQueue<>();
    private final AtomicInteger awaitersCounter = new AtomicInteger();
    private final ScheduledExecutorService executor;
    private final MessageCache messageCache;

    public LongPollingQueue(MessageCache messageCache) {
        this.messageCache = messageCache;
        executor = Executors.newScheduledThreadPool(2, r -> {
            Thread t = new Thread(r);
            t.setName("LongPoll-Timeout-Worker-" + t.getName());
            t.setDaemon(true);
            t.setUncaughtExceptionHandler((thread, e) -> {
                log.error("Uncaught exception in LongPoll-Timeout-Worker-{}, {}",
                        thread.getName(), e);
            });
            return t;
        });
    }

    public int getAwaitersCounter() {
        return awaitersCounter.get();
    }

    /**
     * Добавляет ожидающее соединение. Если для этого пользователя и чата уже есть ожидание – заменяет его.
     * @param userWaitingConnection объект ожидания
     */
    public void addWaitingConnection(UserWaitingConnection userWaitingConnection) {
        List<Message> newMessages = messageCache.getMessagesForChat(userWaitingConnection.getChatId(),
                userWaitingConnection.getLastMessageId());
        if (!newMessages.isEmpty()) {
            userWaitingConnection.sendResponse(newMessages);
            return;
        }

        Iterator<UserWaitingConnection> iterator = queue.iterator();
        while (iterator.hasNext()) {
            UserWaitingConnection next = iterator.next();
            if (next.getUserId().equals(userWaitingConnection.getUserId()) &&
                    next.getChatId().equals(userWaitingConnection.getChatId())) {
                log.debug("Replacing existing waiter with nickname {}",
                        userWaitingConnection.getNickname());
                next.sendSubstitutionResponse();
                iterator.remove();
                awaitersCounter.decrementAndGet();
            }
        }

        queue.offer(userWaitingConnection);
        int count = awaitersCounter.incrementAndGet();
        log.debug("Added waiter with nickname{}. Total waiting: {}",
                userWaitingConnection.getNickname(), count);

        ScheduledFuture<?> timeout = executor.schedule(() -> {
            if (userWaitingConnection.markResponded()) {
                log.debug("Long poll timeout for user {}", userWaitingConnection.getNickname());
                userWaitingConnection.createResponse(Collections.emptyList(), false);
            }
        }, INACTIVITY, TimeUnit.MILLISECONDS);
        userWaitingConnection.setTimeout(timeout);
    }

    /**
     * Удаляет соединение из очереди (например, после ответа).
     */
    public void removeWaitingConnection(UserWaitingConnection userWaitingConnection) {
        boolean removed = queue.remove(userWaitingConnection);
        if (removed) {
            int count = awaitersCounter.decrementAndGet();
            log.debug("Removed waiting connection {}. Total waiting: {}",
                    userWaitingConnection.getNickname(), count);
        }
    }

    /**
     * Уведомляет всех ожидающих клиентов, которые должны получить новое сообщение.
     * @param message новое сообщение
     */
    public void notifyWaitersAboutMessage(Message message) {
        Iterator<UserWaitingConnection> iter = queue.iterator();
        while (iter.hasNext()) {
            UserWaitingConnection next = iter.next();
            if (next.isMessageRelevant(message)) {
                iter.remove();
                awaitersCounter.decrementAndGet();

                if (message.getType() == MessageType.SYSTEM) {
                    next.sendResponse(Collections.singletonList(message));
                } else {
                    List<Message> newMessages = messageCache.getMessagesForChat(next.getChatId(),
                            next.getLastMessageId());
                    next.sendResponse(newMessages);
                }
            }
        }
    }

    /**
     * Уведомляет указанного пользователя о необходимости обновить список чатов (например, при добавлении в группу).
     * Отправляет системное сообщение, которое клиент интерпретирует как сигнал обновить список чатов.
     */
    public void notifyUserAboutNewChat(Long participantId, Long initiatorId,
                                       SessionManager sessionManager, MessageService messageService) throws SQLException {
        Iterator<UserWaitingConnection> iter = queue.iterator();
        while (iter.hasNext()) {
            UserWaitingConnection waiter = iter.next();
            if (waiter.getUserId().equals(participantId)) {
                iter.remove();
                awaitersCounter.decrementAndGet();

                MessageDTO sysMsgDTO = new MessageDTO(0L, initiatorId, "CHAT_LIST_UPDATED");
                sysMsgDTO.setType(MessageType.SYSTEM);
                Message sysMsg = messageService.save(sysMsgDTO);
                messageCache.add(sysMsg);

                notifyWaitersAboutMessage(sysMsg);
            }
        }
    }

    /**
     * Принудительно завершает все ожидающие соединения указанного пользователя (при кике).
     */
    public void kickUser(Long userId) {
        Iterator<UserWaitingConnection> iter = queue.iterator();
        while (iter.hasNext()) {
            UserWaitingConnection waiter = iter.next();
            if (waiter.getUserId().equals(userId)) {
                iter.remove();
                awaitersCounter.decrementAndGet();
                waiter.sendResponse(Collections.emptyList());
                break;
            }
        }
    }

    public void shutdown() {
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