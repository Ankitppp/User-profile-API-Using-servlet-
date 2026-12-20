package com.example.profile.filter;

import com.example.profile.caching.CacheService;
import com.example.profile.dao.UserDao;
import com.example.profile.model.User;
import com.example.profile.util.JsonUtil;
import jakarta.servlet.*;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.Base64;
import java.util.HexFormat;
import java.util.Optional;
import org.mindrot.jbcrypt.BCrypt;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;

import static org.postgresql.shaded.com.ongres.scram.common.ScramFunctions.hmac;

/** HTTP Basic authentication (username:password) for /api/profile. */
public class AuthFilter implements Filter {
    public static final String ATTR_USER = "authUser";
    // Used to keep timing similar when the username does not exist.
    private static final String DUMMY_HASH = BCrypt.hashpw("dummy-password", BCrypt.gensalt(12));
    private final UserDao dao;
    private final CacheService cache;
    private final int authTtlSeconds;

    private final byte[] secret;

    public AuthFilter(UserDao dao, CacheService cache, int authTtlSeconds, String cacheSecret) {
          if (cacheSecret == null || cacheSecret.length() < 16) {
               throw new IllegalStateException("AUTH_CACHE_SECRET must be set (16+ chars)");
          }
        this.dao = dao;
        this.cache = cache;
        this.authTtlSeconds = authTtlSeconds;
        this.secret = cacheSecret.getBytes(StandardCharsets.UTF_8);
    }


    public static String cacheKey(String username) {
        return "auth:" + username;
    }

    @Override
    public void doFilter(ServletRequest request, ServletResponse response, FilterChain chain)
            throws IOException, ServletException {
        HttpServletRequest req = (HttpServletRequest) request;
        HttpServletResponse resp = (HttpServletResponse) response;

        String header = req.getHeader("Authorization");

        if (header == null || !header.regionMatches(true, 0, "Basic ", 0, 6)) {
            deny(resp);
            return;
        }
        try {
            String decoded = new String(Base64.getDecoder().decode(header.substring(6).trim()), StandardCharsets.UTF_8);
            int i = decoded.indexOf(':');
            if (i < 0) { deny(resp); return; }
            String username = decoded.substring(0, i);
            String password = decoded.substring(i + 1);
            String fingerprint = hmac(decoded);
            CachedAuth hit = cache.get(cacheKey(username), CachedAuth.class);
            if (hit != null && hit.fingerprint != null
                    && MessageDigest.isEqual(
                    hit.fingerprint.getBytes(StandardCharsets.UTF_8),
                    fingerprint.getBytes(StandardCharsets.UTF_8))) {
                req.setAttribute(ATTR_USER, hit.toUser());
                chain.doFilter(request, response);
                return;
            }
            Optional<User> user = dao.findByUsername(username);
            boolean ok = BCrypt.checkpw(password, user.map(u -> u.passwordHash).orElse(DUMMY_HASH)) && user.isPresent();
            if (!ok) { deny(resp); return; }
            cache.set(cacheKey(username), CachedAuth.from(user.get(), fingerprint), authTtlSeconds);
            req.setAttribute(ATTR_USER, user.get());
            chain.doFilter(request, response);
        } catch (IllegalArgumentException e) {
            deny(resp);
        } catch (java.sql.SQLException e) {
            throw new ServletException(e);
        }
    }

    private String hmac(String data) {
        try {
            Mac mac = Mac.getInstance("HmacSHA256");
            mac.init(new SecretKeySpec(secret, "HmacSHA256"));
            return HexFormat.of().formatHex(mac.doFinal(data.getBytes(StandardCharsets.UTF_8)));
        } catch (Exception e) {
            throw new IllegalStateException(e);
        }
    }

    private void deny(HttpServletResponse resp) throws IOException {
        resp.setHeader("WWW-Authenticate", "Basic realm=\"profile\"");
        JsonUtil.error(resp, 401, "Invalid or missing credentials");
    }
}
