package com.example.profile.config;

import com.example.profile.caching.CacheService;
import com.example.profile.dao.UserDao;
import com.example.profile.filter.AuthFilter;
import com.example.profile.filter.RequestLoggingFilter;
import com.example.profile.servlet.ProfileServlet;
import com.example.profile.servlet.RegistrationServlet;
import com.zaxxer.hikari.HikariDataSource;
import jakarta.servlet.DispatcherType;
import jakarta.servlet.ServletContext;
import jakarta.servlet.ServletContextEvent;
import jakarta.servlet.ServletContextListener;
import jakarta.servlet.annotation.WebListener;
import java.util.EnumSet;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import java.util.TimeZone;

/**
 * Bootstraps the app: DB pool, schema, filters (in explicit order) and servlets.
 * Config via env vars: DB_URL, DB_USER, DB_PASSWORD.
 */
@WebListener
public class AppInitializer implements ServletContextListener {
    private static final Logger log = LoggerFactory.getLogger(AppInitializer.class);

    private HikariDataSource ds;

    private CacheService cache;

    @Override
    public void contextInitialized(ServletContextEvent sce) {
        try {

            TimeZone.setDefault(TimeZone.getTimeZone("UTC"));

            // 1. Initialise PostgreSQL connection pool
            ds = DatabaseConfig.createDataSource();

            // 2. Apply database migrations
            DatabaseMigrator.migrate(ds);

            // 3. Initialise Redis
            cache = RedisConfig.createCacheService();

            // 4. Initialise application dependencies
            UserDao dao = new UserDao(ds);

            int ttl = AppProperties.getInt(
                    "CACHE_TTL_SECONDS", 300
            );

            int authTtl = AppProperties.getInt(
                    "AUTH_CACHE_TTL_SECONDS", 60
            );

            String secret = AppProperties.get(
                    "AUTH_CACHE_SECRET",
                    "redisdefaultsecretkey"
            );

            ServletContext ctx = sce.getServletContext();

            // 5. Register filters
            var dispatch = EnumSet.of(DispatcherType.REQUEST);
            ctx.addFilter(
                    "requestLogging",
                    new RequestLoggingFilter()
            ).addMappingForUrlPatterns(
                    dispatch, false, "/api/*"
            );

            ctx.addFilter(
                    "auth",
                    new AuthFilter(dao, cache, authTtl, secret)
            ).addMappingForUrlPatterns(
                    dispatch, false, "/api/profile"
            );

            // 6. Register servlets
            ctx.addServlet(
                    "registration",
                    new RegistrationServlet(dao)
            ).addMapping("/api/register");

            ctx.addServlet(
                    "profile",
                    new ProfileServlet(dao, cache, ttl)
            ).addMapping("/api/profile");

            log.info("Application initialised successfully");
        }
        catch (Exception e) {
            if (cache != null) {
                try {
                    cache.close();
                } catch (Exception cleanupError) {
                    e.addSuppressed(cleanupError);
                }
            }
            if (ds != null) {
                try {
                    ds.close();
                } catch (Exception cleanupError) {
                    e.addSuppressed(cleanupError);
                }
            }
            throw new IllegalStateException(
                    "Application startup failed", e
            );
        }
      }
    @Override
    public void contextDestroyed(ServletContextEvent sce) {

        log.info("Shutting down application resources");

        if (cache != null) {
            cache.close();
        }

        if (ds != null) {
            ds.close();
        }
    }
}
