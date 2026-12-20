package com.example.profile.caching;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import redis.clients.jedis.Jedis;
import redis.clients.jedis.JedisPool;
import redis.clients.jedis.JedisPoolConfig;

public class CacheService {

    private static final Logger log = LoggerFactory.getLogger(CacheService.class);
    private final JedisPool pool;
    private final ObjectMapper mapper = new ObjectMapper().registerModule(new JavaTimeModule());
    public CacheService(String host, int port, String password) {
        JedisPoolConfig cfg = new JedisPoolConfig();
        cfg.setMaxTotal(20);
        cfg.setMaxIdle(10);
        cfg.setMinIdle(2);
        cfg.setTestOnBorrow(true);
        this.pool = new JedisPool(cfg, host, port, 2000,
                (password == null || password.isBlank()) ? null : password);
    }

    public <T> T get(String key, Class<T> type) {
        try (Jedis j = pool.getResource()) {
            String json = j.get(key);
            return json == null ? null : mapper.readValue(json, type);
        } catch (Exception e) {
            log.warn("Cache GET failed for {}: {}", key, e.getMessage());
            return null;
        }
    }

    public void set(String key, Object value, int ttlSeconds) {
        try (Jedis j = pool.getResource()) {
            j.setex(key, ttlSeconds, mapper.writeValueAsString(value));
        } catch (Exception e) {
            log.warn("Cache SET failed for {}: {}", key, e.getMessage());
        }
    }

    public void delete(String key) {
        try (Jedis j = pool.getResource()) {
            j.del(key);
        } catch (Exception e) {
            log.warn("Cache DEL failed for {}: {}", key, e.getMessage());
        }
    }
    public void close() { pool.close(); }

}
