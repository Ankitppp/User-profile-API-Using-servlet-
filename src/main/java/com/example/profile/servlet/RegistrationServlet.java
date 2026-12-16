package com.example.profile.servlet;

import com.example.profile.dao.UserDao;
import com.example.profile.util.ApiException;
import com.example.profile.util.JsonUtil;
import com.example.profile.util.Validation;
import com.fasterxml.jackson.databind.JsonNode;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.sql.SQLException;
import java.util.Map;
import org.mindrot.jbcrypt.BCrypt;

/** POST /api/register */
public class RegistrationServlet extends ApiServlet {
    private final UserDao dao;

    public RegistrationServlet(UserDao dao) { this.dao = dao; }

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp) throws IOException {

        JsonNode body = JsonUtil.readBody(req);

        String username = JsonUtil.text(body, "username");
        String password = JsonUtil.text(body, "password");
        String email = JsonUtil.text(body, "email");
        String fullName = JsonUtil.text(body, "fullName");

        Validation.username(username);
        Validation.password(password);
        Validation.email(email);
         Validation.fullName(fullName);

        try {
            dao.insert(username, BCrypt.hashpw(password, BCrypt.gensalt(12)), email, fullName);
        } catch (SQLException e) {
            if ("23505".equals(e.getSQLState()))
                throw new ApiException(409, "username or email already registered");
            throw new RuntimeException(e);
        }
        JsonUtil.write(resp, 201, Map.of("message", "registered", "username", username));
    }
}
