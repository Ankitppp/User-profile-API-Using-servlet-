package com.example.profile.config;

import com.zaxxer.hikari.HikariConfig;
import com.zaxxer.hikari.HikariDataSource;

public class DatabaseConfig {

    public static HikariDataSource createDataSource() {

        HikariConfig cfg = new HikariConfig();

        cfg.setDriverClassName("org.postgresql.Driver");

        cfg.setJdbcUrl(
                AppProperties.get(
                        "DB_URL",
                        "jdbc:postgresql://localhost:5432/profiledb"
                )
        );

        cfg.setUsername(
                AppProperties.get("DB_USER", "postgres")
        );

        cfg.setPassword(
                AppProperties.get("DB_PASSWORD", "postgres")
        );

        cfg.setMaximumPoolSize(
                AppProperties.getInt("DB_POOL_SIZE", 10)
        );

        cfg.setMinimumIdle(
                AppProperties.getInt("DB_MIN_IDLE", 2)
        );

        cfg.setConnectionTimeout(30000);

        cfg.setPoolName("ProfileDBPool");

        return new HikariDataSource(cfg);
    }
}