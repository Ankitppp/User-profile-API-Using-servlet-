package com.example.profile.filter;

import com.example.profile.dao.UserDao;
import com.example.profile.model.User;
import com.example.profile.util.JsonUtil;
import jakarta.servlet.*;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.Base64;
import java.util.Optional;
import org.mindrot.jbcrypt.BCrypt;

/** HTTP Basic authentication (username:password) for /api/profile. */
public class AuthFilter implements Filter {
    public static final String ATTR_USER = "authUser";
    // Used to keep timing similar when the username does not exist.
    private static final String DUMMY_HASH = BCrypt.hashpw("dummy-password", BCrypt.gensalt(12));
    private final UserDao dao;

    public AuthFilter(UserDao dao) { this.dao = dao; }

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
            Optional<User> user = dao.findByUsername(username);
//            System.out.println(user.map(u -> u.username).orElse("User not found") + " " + user.map(u -> u.passwordHash).orElse("Password hash not found"));
            boolean ok = BCrypt.checkpw(password, user.map(u -> u.passwordHash).orElse(DUMMY_HASH)) && user.isPresent();
            if (!ok) { deny(resp); return; }

            req.setAttribute(ATTR_USER, user.get());
            chain.doFilter(request, response);
        } catch (IllegalArgumentException e) {   // bad base64
            deny(resp);
        } catch (java.sql.SQLException e) {
            throw new ServletException(e);
        }
    }

    private void deny(HttpServletResponse resp) throws IOException {
        resp.setHeader("WWW-Authenticate", "Basic realm=\"profile\"");
        JsonUtil.error(resp, 401, "Invalid or missing credentials");
    }
}
