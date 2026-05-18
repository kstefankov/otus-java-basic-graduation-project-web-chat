package ru.otus.java.basic.project.initAppConfiguration;

import java.util.Map;

/**
 * Настраивает параметры Flyway
 * 1. Задает плейсхолдеры для скриптов миграции - загрузка из properties
 * 2. Задает папку со скриптами
 */
public class MigrationConfig {
    private static final Map<String, String> placeholders = Map.of(
            "ADMIN_NICKNAME", AppPropertiesConfig.getSecret("chat.firstadmin.username"),
            "ADMIN_PWD", AppPropertiesConfig.getSecret("chat.firstadmin.password")
    );

    private static final String LOCATIONS = "classpath:db/migration";

    public static Map<String, String> getPlaceholders() {
        return placeholders;
    }

    public static String getLocations() {
        return LOCATIONS;
    }
}
