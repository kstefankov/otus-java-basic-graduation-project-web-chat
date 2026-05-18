package ru.otus.java.basic.project.datasources;

import com.zaxxer.hikari.HikariConfig;
import com.zaxxer.hikari.HikariDataSource;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import ru.otus.java.basic.project.initAppConfiguration.AppPropertiesConfig;

import javax.sql.DataSource;
import java.sql.*;

/**
 * Пул соединений с базой данных на основе HikariCP.
 * При создании автоматически создаёт необходимые таблицы и последовательности через CreateDBInstances.
 */
public class DataSourcePool {
    private final HikariDataSource dataSource;

    private static final Logger log = LogManager.getLogger(DataSourcePool.class);

    public DataSourcePool() {
        dataSource = new HikariDataSource(config());
    }

    /**
     * Формирует конфигурацию HikariCP из свойств приложения.
     */
    private HikariConfig config() {
        HikariConfig config = new HikariConfig();
        config.setJdbcUrl(AppPropertiesConfig.getSecret("db.url"));
        config.setUsername(AppPropertiesConfig.getSecret("db.username"));
        config.setPassword(AppPropertiesConfig.getSecret("db.password"));

        config.setMaximumPoolSize(AppPropertiesConfig.getInt("db.pool.max", 10));
        config.setMinimumIdle(AppPropertiesConfig.getInt("db.pool.min.idle", 5));
        config.setMaxLifetime(AppPropertiesConfig.getInt("db.pool.max.lifetime", 1800000));
        config.setConnectionTimeout(AppPropertiesConfig.getInt("db.pool.connection.timeout", 60000));
        config.setIdleTimeout(AppPropertiesConfig.getInt("db.pool.idle.timeout", 300000));
        return config;
    }

    /**
     * @return соединение из пула
     */
    public Connection getConnection() throws SQLException {
        return dataSource.getConnection();
    }

    /**
     * Закрывает пул соединений.
     */
    public void closeConnection() throws SQLException {
        if (dataSource != null && !dataSource.isClosed()) {
            dataSource.close();
        }
    }

    public DataSource getDataSource() {
        return dataSource;
    }
}
