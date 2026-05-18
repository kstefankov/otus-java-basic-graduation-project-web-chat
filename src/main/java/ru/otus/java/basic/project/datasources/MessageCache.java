package ru.otus.java.basic.project.datasources;

import ru.otus.java.basic.project.initAppConfiguration.AppPropertiesConfig;
import ru.otus.java.basic.project.entities.Message;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.locks.ReadWriteLock;
import java.util.concurrent.locks.ReentrantReadWriteLock;
import java.util.stream.Collectors;

/**
 * Кэш для сообщений. Для каждого чата хранит ограниченное количество последних сообщений.
 * Поддерживает потокобезопасное добавление и чтение.
 */
public class MessageCache {
    private static final int MAX_PER_CHAT = AppPropertiesConfig.getInt("cache.messages.per.chat", 100);
    private final Map<Long, ChatMessages> cache = new ConcurrentHashMap<>();

    /**
     * Добавляет сообщение в кэш для соответствующего чата.
     * Если чата ещё нет в кэше, создаётся новое хранилище.
     * @param msg добавляемое сообщение
     */
    public void add(Message msg) {
        cache.computeIfAbsent(msg.getChatId(), k -> new ChatMessages(MAX_PER_CHAT)).add(msg);
    }

    /**
     * Возвращает сообщения чата, имеющие id > lastId.
     * @param chatId идентификатор чата
     * @param lastId нижняя граница (исключительно)
     * @return список новых сообщений
     */
    public List<Message> getMessagesForChat(Long chatId, Long lastId) {
        ChatMessages cm = cache.get(chatId);
        return cm == null ? Collections.emptyList() : cm.getMessagesAfter(lastId);
    }

    public void initChat(Long chatId, List<Message> messages) {
        ChatMessages cm = new ChatMessages(MAX_PER_CHAT);
        cm.initialize(messages);
        cache.put(chatId, cm);
    }

    /**
     * Удаляет все сообщения, отправленные указанным пользователем, из кэша всех чатов.
     * @param userId идентификатор пользователя
     */
    public void removeMessagesByUserId(Long userId) {
        cache.values().forEach(cm -> {
            cm.lock.writeLock().lock();
            try {
                cm.messages.removeIf(m -> m.getUserId().equals(userId));
            } finally {
                cm.lock.writeLock().unlock();
            }
        });
    }

    /**
     * Внутренний класс, хранящий сообщения для одного чата с ограничением по размеру.
     * Потокобезопасные методы
     */
    private static class ChatMessages {
        private final int maxSize;
        private final List<Message> messages = new ArrayList<>();
        private final ReadWriteLock lock = new ReentrantReadWriteLock();

        ChatMessages(int maxSize) {
            this.maxSize = maxSize;
        }

        void initialize(List<Message> msgs) {
            lock.writeLock().lock();
            try {
                messages.clear();
                messages.addAll(msgs);
            } finally {
                lock.writeLock().unlock();
            }
        }

        void add(Message msg) {
            lock.writeLock().lock();
            try {
                boolean exists = messages.stream()
                        .anyMatch(m -> m.getId().equals(msg.getId()));
                if (!exists) {
                    if (messages.size() > maxSize) {
                        messages.remove(0);
                    }
                    messages.add(msg);
                }
            } finally {
                lock.writeLock().unlock();
            }
        }

        List<Message> getMessagesAfter(Long lastId) {
            lock.readLock().lock();
            try {
                return messages.stream()
                        .filter(m -> m.getId() > lastId)
                        .collect(Collectors.toList());
            } finally {
                lock.readLock().unlock();
            }
        }
    }
}
