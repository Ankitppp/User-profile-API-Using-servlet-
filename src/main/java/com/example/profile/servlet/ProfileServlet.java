package com.example.profile.servlet;

import com.example.profile.caching.CacheService;
import com.example.profile.dao.UserDao;
import com.example.profile.filter.AuthFilter;
import com.example.profile.model.User;
import com.example.profile.util.ApiException;
import com.example.profile.util.JsonUtil;
import com.example.profile.util.Validation;
import com.fasterxml.jackson.databind.JsonNode;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.sql.SQLException;
import java.util.LinkedHashMap;
import java.util.Map;
import org.mindrot.jbcrypt.BCrypt;

/** GET / PUT / DELETE /api/profile  (authenticated by AuthFilter via HTTP Basic). */
public class ProfileServlet extends ApiServlet {
    private final UserDao dao;
    private final CacheService cache;

    private final int ttl;

    public ProfileServlet(UserDao dao,CacheService cache,int ttl) {
            this.dao = dao;
            this.cache=cache;
            this.ttl = ttl;
        }

    private User current(HttpServletRequest req) {
        return (User) req.getAttribute(AuthFilter.ATTR_USER);
    }

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        JsonUtil.write(resp, 200, view(current(req)));
    }

    @Override
    protected void doPut(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        User u = current(req);
        JsonNode body = JsonUtil.readBody(req);

        String email = body.has("email") ? JsonUtil.text(body, "email") : u.email;
        String fullName = body.has("fullName") ? JsonUtil.text(body, "fullName") : u.fullName;
        Validation.email(email);
        Validation.fullName(fullName);

        String newHash = null;
        if (body.has("password")) {
            String pw = JsonUtil.text(body, "password");
            Validation.password(pw);
            newHash = BCrypt.hashpw(pw, BCrypt.gensalt(12));
        }
        try {
            dao.update(u.id, email, fullName, newHash);
            cache.delete(AuthFilter.cacheKey(u.username));
            u = dao.findByUsername(u.username).orElseThrow();
        } catch (SQLException e) {
            if ("23505".equals(e.getSQLState())) throw new ApiException(409, "email already in use");
            throw new RuntimeException(e);
        }
        JsonUtil.write(resp, 200, view(u));
    }

    @Override
    protected void doDelete(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        User u = current(req);
        try {
            dao.delete(u.id);
        } catch (SQLException e) {
            throw new RuntimeException(e);
        }
        cache.delete(AuthFilter.cacheKey(u.username));       // user is gone, drop cached auth
        resp.setStatus(204);
    }

    private Map<String, Object> view(User u) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("username", u.username);
        m.put("email", u.email);
        m.put("fullName", u.fullName);
        m.put("createdAt", u.createdAt.toString());
        m.put("updatedAt", u.updatedAt.toString());
        return m;
    }
}
