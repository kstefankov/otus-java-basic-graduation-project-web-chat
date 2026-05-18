package ru.otus.java.basic.project;

import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import ru.otus.java.basic.project.enums.Roles;

import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;

/**
 * Менеджер пользовательских сессий. Хранит активные сессии (токен -> UserSession),
 * а также nickname -> токен. Периодически чистит просроченные сессии (TTL 30 минут).
 */
public class SessionManager {
    private final Map<String, UserSession> sessions = new ConcurrentHashMap<>();
    private final Map<String, String> nicknameToToken = new ConcurrentHashMap<>();
    private final ScheduledExecutorService executor;

    private static final Logger log = LogManager.getLogger(SessionManager.class);


    public SessionManager() {
        this.executor = Executors.newScheduledThreadPool(1, r -> {
            Thread t = new Thread(r);
            t.setName("SessionManager-Timeout-Worker-" + t.getName());
            t.setDaemon(true);
            t.setUncaughtExceptionHandler((thread, e) -> {
                log.error("Uncaught exception in SessionManager-Timeout-Worker-{}, {}",
                        thread.getName(), e);
            });
            return t;
        });
        executor.scheduleAtFixedRate(this::cleanupSessions, 5, 5, TimeUnit.MINUTES);
    }

    /**
     * Создаёт новую сессию для пользователя. Если у пользователя уже была сессия – заменяет её.
     */
    public UserSession createSession(Long userId, String nickname, Roles role) {
        String oldToken = nicknameToToken.get(nickname);
        if (oldToken != null) {
            sessions.remove(oldToken);
        }
        UserSession session = new UserSession(userId, nickname, role);
        sessions.put(session.getToken(), session);
        nicknameToToken.put(nickname, session.getToken());
        return session;
    }

    /**
     * Проверяет валидность токена и обновляет время последней активности сессии.
     * @return объект UserSession или null, если токен недействителен
     */
    public UserSession validateToken(String token) {
        UserSession session = sessions.get(token);
        if (session != null) {
            session.updateLastActivity();
            return session;
        }
        return null;
    }

    /**
     * Инвалидирует конкретный токен (logout).
     */
    public void invalidateToken(String token) {
        UserSession session = sessions.remove(token);
        if (session != null) {
            nicknameToToken.remove(session.getNickname(), token);
        }
    }

    /**
     * Инвалидирует сессию по nickname (при кике или удалении пользователя).
     */
    public void invalidateByNickname(String nickname) {
        String token = nicknameToToken.remove(nickname);
        if (token != null) {
            sessions.remove(token);
        }
    }

    public Map<String, UserSession> getActiveSessions() {
        return new ConcurrentHashMap<>(sessions);
    }

    /**
     * Периодическая чистка: удаляет сессии, у которых lastActivity старше 30 минут.
     */
    private void cleanupSessions() {
        long now = System.currentTimeMillis();
        long ttl = 30 * 60 * 1000L;
        sessions.entrySet().removeIf(
                entry -> {
                    if ((now - entry.getValue().getLastActivity()) > ttl) {
                        nicknameToToken.remove(entry.getValue().getNickname());
                        return true;
                    }
                    return false;
                });
    }

    public Long getCurrentChatId(Long userId) {
        return sessions.values().stream()
                .filter(us -> us.getUserId().equals(userId))
                .findFirst()
                .map(UserSession::getCurrentChatId)
                .orElse(0L);
    }

    public void setCurrentChatId(Long userId, Long chatId) {
        UserSession session = sessions.values().stream()
                .filter(us -> us.getUserId().equals(userId))
                .findFirst().orElse(null);
        if (session != null) {
            session.setCurrentChatId(chatId);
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

    /**
     * Внутренний класс, представляющий одну пользовательскую сессию.
     */
    public static class UserSession {
        private final String token;
        private final Long userId;
        private final String nickname;
        private final Roles role;
        private final long createdAt;
        private volatile long lastActivity;
        private volatile Long currentChatId = 0L;

        public UserSession(Long userId, String nickname, Roles role) {
            this.token = UUID.randomUUID().toString();
            this.userId = userId;
            this.nickname = nickname;
            this.role = role;
            this.createdAt = System.currentTimeMillis();
            this.lastActivity = createdAt;
        }

        public String getToken() {
            return token;
        }

        public Long getUserId() {
            return userId;
        }

        public String getNickname() {
            return nickname;
        }

        public Roles getRole() {
            return role;
        }

        public long getLastActivity() {
            return lastActivity;
        }

        public void updateLastActivity() {
            this.lastActivity = System.currentTimeMillis();
        }

        public void setCurrentChatId(Long id) {
            this.currentChatId = id;
            this.lastActivity = System.currentTimeMillis();
        }

        public Long getCurrentChatId() {
            return currentChatId;
        }
    }
}
