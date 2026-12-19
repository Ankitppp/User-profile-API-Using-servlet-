package com.example.profile.config;

import com.example.profile.dao.UserDao;
import com.example.profile.filter.AuthFilter;
import com.example.profile.filter.RequestLoggingFilter;
import com.example.profile.servlet.ProfileServlet;
import com.example.profile.servlet.RegistrationServlet;
import com.zaxxer.hikari.HikariConfig;
import com.zaxxer.hikari.HikariDataSource;
import jakarta.servlet.DispatcherType;
import jakarta.servlet.ServletContext;
import jakarta.servlet.ServletContextEvent;
import jakarta.servlet.ServletContextListener;
import jakarta.servlet.annotation.WebListener;
import java.sql.Connection;
import java.sql.Statement;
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

    @Override
    public void contextInitialized(ServletContextEvent sce) {
        TimeZone.setDefault(TimeZone.getTimeZone("UTC"));
        HikariConfig cfg = new HikariConfig();
        cfg.setDriverClassName("org.postgresql.Driver");   // add this
        cfg.setJdbcUrl(env("DB_URL", "jdbc:postgresql://profile-postgres:5432/profiledb"));
        cfg.setUsername(env("DB_USER", "postgres"));
        cfg.setPassword(env("DB_PASSWORD", "postgres"));
        cfg.setMaximumPoolSize(10);
        ds = new HikariDataSource(cfg);

        createSchema();
        UserDao dao = new UserDao(ds);
        ServletContext ctx = sce.getServletContext();

        // Filter order = registration order: logging first, then auth.
        var dispatch = EnumSet.of(DispatcherType.REQUEST);
        ctx.addFilter("requestLogging", new RequestLoggingFilter())
           .addMappingForUrlPatterns(dispatch, false, "/api/*");
        ctx.addFilter("auth", new AuthFilter(dao))
           .addMappingForUrlPatterns(dispatch, false, "/api/profile");

        ctx.addServlet("registration", new RegistrationServlet(dao)).addMapping("/api/register");
        ctx.addServlet("profile", new ProfileServlet(dao)).addMapping("/api/profile");
        log.info("Application initialised");
    }

    @Override
    public void contextDestroyed(ServletContextEvent sce) {
        if (ds != null) ds.close();
    }

    private void createSchema() {
        String ddl = """
            CREATE TABLE IF NOT EXISTS users (
                id            BIGSERIAL PRIMARY KEY,
                username      VARCHAR(50)  NOT NULL UNIQUE,
                password_hash VARCHAR(100) NOT NULL,
                email         VARCHAR(255) NOT NULL UNIQUE,
                full_name     VARCHAR(100),
                created_at    TIMESTAMPTZ  NOT NULL DEFAULT now(),
                updated_at    TIMESTAMPTZ  NOT NULL DEFAULT now()
            )""";
        try (Connection c = ds.getConnection(); Statement s = c.createStatement()) {
            s.execute(ddl);
        } catch (Exception e) {
            throw new IllegalStateException("Cannot initialise database schema", e);
        }
    }

    private static String env(String k, String def) {
        String v = System.getenv(k);
        return v == null || v.isBlank() ? def : v;
    }
}
