package ru.otus.java.basic.project.datasources;

import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import ru.otus.java.basic.project.entities.Chat;
import ru.otus.java.basic.project.services.ChatService;

import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Кэш для объектов Chat. Хранит все чаты в памяти для быстрого доступа.
 * Инициализируется при старте сервера путём загрузки всех чатов из БД.
 */
public class ChatCache {
    private final Map<Long, Chat> cache = new ConcurrentHashMap<>();
    private final ChatService chatService;

    private static final Logger log = LogManager.getLogger(ChatCache.class);

    public ChatCache(ChatService chatService) {
        this.chatService = chatService;
        init();
    }

    /**
     * Загружает все чаты из БД и помещает их в кэш.
     * Вызывается при создании объекта.
     */
    private void init() {
        try {
            List<Chat> chats = chatService.findAll();
            for (Chat chat : chats) {
                cache.put(chat.getId(), chat);
            }
            log.info("ChatCache initialized with {} chats", chats.size());
        } catch (Exception e) {
            log.error("Failed to load chats into cache", e);
            throw new RuntimeException("ChatCache initialization failed", e);
        }
    }

    /**
     * Возвращает чат по id из кэша.
     * @param chatId идентификатор чата
     * @return объект Chat или null, если не найден
     */
    public Chat getChat(Long chatId) {
        return cache.get(chatId);
    }

    /**
     * Добавляет или обновляет чат в кэше.
     * @param chat объект чата
     */
    public void putChat(Chat chat) {
        cache.put(chat.getId(), chat);
    }

    public Collection<Chat> getAllChats() {
        return cache.values();
    }

    /**
     * Удаляет чат из кэша по id.
     * @param chatId идентификатор чата
     */
    public void remove(Long chatId) {
        cache.remove(chatId);
    }
}