package com.prescripto.util;

import com.zaxxer.hikari.HikariConfig;
import com.zaxxer.hikari.HikariDataSource;

import java.sql.Connection;
import java.sql.SQLException;

public class DBConnection {
    private static volatile HikariDataSource dataSource;
    private static final Object LOCK = new Object();

    public static HikariDataSource getDataSource() {
        if (dataSource == null || dataSource.isClosed()) {
            synchronized (LOCK) {
                if (dataSource == null || dataSource.isClosed()) {
                    HikariConfig config = new HikariConfig();
                    config.setDriverClassName("org.h2.Driver");
                    config.setJdbcUrl(AppConfig.getDbUrl());
                    config.setUsername(AppConfig.getDbUser());
                    config.setPassword(AppConfig.getDbPassword());
                    config.setPoolName("PrescriptoPool");
                    config.setMaximumPoolSize(AppConfig.getIntEnv("PRESCRIPTO_DB_POOL_SIZE", 10));
                    config.setMinimumIdle(2);
                    config.setConnectionTimeout(10000);
                    config.setIdleTimeout(300000);
                    config.setMaxLifetime(1200000);
                    config.addDataSourceProperty("cachePrepStmts", "true");
                    dataSource = new HikariDataSource(config);
                }
            }
        }
        return dataSource;
    }

    public static Connection getConnection() {
        try {
            return getDataSource().getConnection();
        } catch (SQLException e) {
            throw new RuntimeException("Database connection failed: " + e.getMessage(), e);
        }
    }

    public static void shutdown() {
        synchronized (LOCK) {
            if (dataSource != null && !dataSource.isClosed()) {
                dataSource.close();
                dataSource = null;
            }
        }
    }
}
