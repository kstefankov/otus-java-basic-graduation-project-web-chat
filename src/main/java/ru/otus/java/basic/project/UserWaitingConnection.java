package ru.otus.java.basic.project;

import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import ru.otus.java.basic.project.dto.LongPollResponseDTO;
import ru.otus.java.basic.project.entities.Message;
import ru.otus.java.basic.project.enums.MessageType;

import java.io.IOException;
import java.io.OutputStream;
import java.net.Socket;
import java.util.Collections;
import java.util.List;
import java.util.concurrent.ScheduledFuture;
import java.util.concurrent.atomic.AtomicBoolean;

/**
 * Представляет одно ожидающее long-poll соединение. Хранит информацию о пользователе,
 * чате, последнем полученном ID сообщения и выходной поток. Отвечает за отправку ответа
 * при появлении сообщения или таймауте.
 */
    public class UserWaitingConnection {
    private final String nickname;
    private final Long userId;
    private final Long chatId;
    private final Long lastMessageId;
    private final OutputStream out;
    private final LongPollingQueue longPollingQueue;
    private final AtomicBoolean isResponded = new AtomicBoolean(false);
    private ScheduledFuture<?> timeout;
    private final Socket socket;

    private final static Logger log = LogManager.getLogger(UserWaitingConnection.class);

    public UserWaitingConnection(String nickname, Long userId, Long chatId, Long lastMessageId,
                                 OutputStream out, LongPollingQueue longPollingQueue, Socket socket) {
        this.nickname = nickname;
        this.userId = userId;
        this.chatId = chatId;
        this.lastMessageId = lastMessageId;
        this.out = out;
        this.longPollingQueue = longPollingQueue;
        this.socket = socket;
    }

    public String getNickname() {
        return nickname;
    }

    public Long getUserId() {
        return userId;
    }

    public Long getChatId() {
        return chatId;
    }

    public Long getLastMessageId() {
        return lastMessageId;
    }

    /**
     * Определяет, должно ли данное сообщение быть отправлено этому ожидающему клиенту.
     *
     * @return true, если сообщение относится к тому же чату или является системным
     */
    public boolean isMessageRelevant(Message msg) {
        if (msg.getChatId() == null) {
            return false;
        }
        return (msg.getChatId().equals(this.chatId) || msg.getType() == MessageType.SYSTEM);
    }

    public void setTimeout(ScheduledFuture<?> timeout) {
        this.timeout = timeout;
    }

    /**
     * Отмечает, что ответ уже отправлен (или идёт отправка). Возвращает true, если состояние изменилось.
     */
    public boolean markResponded() {
        return isResponded.compareAndExchange(false, true);
    }

    public void sendResponse(List<Message> messages) {
        createResponse(messages, false);
    }

    public void sendSubstitutionResponse() {
        createResponse(Collections.emptyList(), true);
    }

    /**
     * Формирует и отправляет ответ. При отправке отменяет таймаут и удаляет себя из очереди.
     *
     * @param messages    список сообщений
     * @param substituted флаг, указывающий, что это ответ на замену ожидания (с пустым списком и флагом replaced)
     */
    public void createResponse(List<Message> messages, boolean substituted) {
        if (!markResponded()) {
            return;
        }
        if (timeout != null) {
            timeout.cancel(false);
        }

        if (socket != null && socket.isClosed()) {
            log.debug("Socket already closed for {}, skipping response", nickname);
            longPollingQueue.removeWaitingConnection(this);
            return;
        }

        try {
            if (substituted) {
                String json = "{\"messages\":[],\"replaced\":true}";
                ResponseWriter.sendJsonRaw(out, 200, json);
            } else {
                ResponseWriter.sendJson(out, 200, new LongPollResponseDTO(messages));
            }
        } catch (IOException e) {
            if (e.getMessage() != null && e.getMessage().contains("Socket closed")) {
                log.debug("Socket already closed for {}: {}", nickname, e.getMessage());
            } else {
                log.debug("Failed to send response to {}: {}", nickname, e.getMessage());
            }
        } finally {
            longPollingQueue.removeWaitingConnection(this);
            try {
                if (out != null) {
                    out.close();
                }
            } catch (IOException e) {
                log.trace("Ignored exception while closing stream for {}: {}", nickname, e.getMessage());
            }
            try {
                if (socket != null && !socket.isClosed()) {
                    socket.close();
                }
            } catch (IOException e) {
                log.trace("Ignored exception while closing socket for {}: {}", nickname, e.getMessage());
            }
        }
    }
}
