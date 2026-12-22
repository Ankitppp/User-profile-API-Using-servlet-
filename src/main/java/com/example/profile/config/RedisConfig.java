package com.example.profile.config;

import com.example.profile.caching.CacheService;

public class RedisConfig {

    public static CacheService createCacheService() {

        String host = AppProperties.get(
                "REDIS_HOST", "localhost"
        );

        int port = AppProperties.getInt(
                "REDIS_PORT", 6379
        );

        // Empty password means no authentication.
        String password = AppProperties.get(
                "REDIS_PASSWORD", "password"
        );

        return new CacheService(host, port, password);
    }
}