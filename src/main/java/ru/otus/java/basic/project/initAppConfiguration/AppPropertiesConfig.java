package ru.otus.java.basic.project.initAppConfiguration;

import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import java.io.*;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.*;

/**
 * Загрузка и управление конфигурационными свойствами приложения.
 * Поддерживает два файла: config/config.properties (публичные настройки)
 * и secrets/secrets.properties (чувствительные данные, такие как пароли БД).
 * При отсутствии файлов создаёт их со значениями по умолчанию.
 */
public class AppPropertiesConfig {
    private static final Properties CONFIG = new Properties();
    private static final Properties SECRETS = new Properties();
    private static final Logger log = LogManager.getLogger(AppPropertiesConfig.class);

    private static final Map<String, String> DEFAULT_CONFIG = new HashMap<>();

    private static final Map<String, String> DEFAULT_SECRETS = new HashMap<>();

    private static void initDefaultConfig() {
        DEFAULT_CONFIG.put("server.port", "8081");
        DEFAULT_CONFIG.put("server.page.path", "./static/chat.html");
        DEFAULT_CONFIG.put("server.pool.max", "50");
        DEFAULT_CONFIG.put("db.pool.max", "10");
        DEFAULT_CONFIG.put("db.pool.min.idle", "5");
        DEFAULT_CONFIG.put("db.pool.max.lifetime", "1800000");
        DEFAULT_CONFIG.put("db.pool.connection.timeout", "60000");
        DEFAULT_CONFIG.put("db.pool.idle.timeout", "30000");
        DEFAULT_CONFIG.put("long-poll.timeout.ms", "20000");
        DEFAULT_CONFIG.put("validation.nickname.min", "3");
        DEFAULT_CONFIG.put("validation.nickname.max", "20");
        DEFAULT_CONFIG.put("validation.password.min", "4");
        DEFAULT_CONFIG.put("cache.messages.per.chat", "100");
        DEFAULT_CONFIG.put("page-loader.buffer.size", "1024");
        DEFAULT_CONFIG.put("web.prefix.common", "/chat/api/v1");
    }

    private static void initDefaultSecrets() {
        DEFAULT_SECRETS.put("db.url", "jdbc:postgresql://db:5432/http_chat"); // для локального тестирования: jdbc:postgresql://localhost:5432/http_chat
        DEFAULT_SECRETS.put("db.username", "postgres");
        DEFAULT_SECRETS.put("db.password", "admin");
        DEFAULT_SECRETS.put("chat.firstadmin.username", "Admin");
        DEFAULT_SECRETS.put("chat.firstadmin.password", "admin");
    }

    static {
        initDefaultConfig();
        initDefaultSecrets();
        loadOrGenerate("./config/config.properties", CONFIG, DEFAULT_CONFIG);
        loadOrGenerate("./secrets/secrets.properties", SECRETS, DEFAULT_SECRETS);
    }

    /**
     * Загружает или генерирует файл свойств. Если файл отсутствует – создаёт с дефолтами.
     * Если какие-то ключи отсутствуют – дописывает их в конец файла.
     *
     * @param filename   путь к файлу
     * @param prop       загружаемый объект Properties
     * @param defaultMap карта дефолтных значений
     */
    private static void loadOrGenerate(String filename, Properties prop,
                                       Map<String, String> defaultMap) {
        Path path = Paths.get(filename);
        Properties defaultProp = new Properties();
        defaultMap.forEach(defaultProp::setProperty);

        if (Files.exists(path) && !Files.isDirectory(path)) {
            try (InputStream is = new FileInputStream(path.toFile())) {
                prop.load(is);
            } catch (IOException e) {
                log.error("Error loading config file {}: {}", filename, e);
                throw new RuntimeException(e);
            }

        } else {
            prop.putAll(defaultProp);
            saveFull(filename, prop, "Auto-generated configuration\n");
            log.info("Config file has been saved.");
            return;
        }

        List<String> missedKeys = new ArrayList<>();
        for (String key : defaultProp.stringPropertyNames()) {
            if (!prop.containsKey(key)) {
                missedKeys.add(key);
            }
        }

        if (!missedKeys.isEmpty()) {
            StringBuilder missedPropsBuilder = new StringBuilder();
            try (RandomAccessFile accessFile = new RandomAccessFile(path.toFile(), "rw")) {
                accessFile.seek(accessFile.length() - 1);
                if (accessFile.readByte() != '\n') {
                    missedPropsBuilder.append('\n');
                }
                for (String key : missedKeys) {
                    missedPropsBuilder.append(key).append("=").append(defaultProp.getProperty(key)).append("\n");
                }

                accessFile.seek(path.toFile().length());
                accessFile.write(missedPropsBuilder.toString().getBytes(StandardCharsets.UTF_8));
            } catch (IOException e) {
                log.error("Error updating config file {}: {}", filename, e);
                throw new RuntimeException(e);
            }
            log.info("Config file {} has been updated with {} new properties",
                    filename, missedKeys.size());
        }
    }

    /**
     * Сохраняет весь Properties в файл с комментарием.
     */
    private static void saveFull(String filename, Properties prop, String comment) {
        try (OutputStream out = new FileOutputStream(filename)) {
            prop.store(out, comment);
        } catch (IOException e) {
            log.error("Error creating config file {}: {}", filename, e);
            throw new RuntimeException(e);
        }
    }

    /**
     * Возвращает значение обычного (не секретного) параметра.
     *
     * @param key ключ мапы
     * @return значение или null
     */
    public static String get(String key) {
        return CONFIG.getProperty(key);
    }

    /**
     * Возвращает значение секретного параметра.
     */
    public static String getSecret(String key) {
        return SECRETS.getProperty(key);
    }

    /**
     * Возвращает целочисленное значение с указанным fallback.
     */
    public static int getInt(String key, int fallback) {
        String val = CONFIG.getProperty(key);
        return val != null ? Integer.parseInt(val.trim()) : fallback;
    }

    public static long getLong(String key, long fallback) {
        String val = CONFIG.getProperty(key);
        return val != null ? Long.parseLong(val.trim()) : fallback;
    }

    public static boolean getBoolean(String key, boolean fallback) {
        String val = CONFIG.getProperty(key);
        return val != null ? Boolean.parseBoolean(val.trim()) : fallback;
    }
}
