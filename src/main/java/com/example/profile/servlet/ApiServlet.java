package com.example.profile.servlet;

import com.example.profile.util.ApiException;
import com.example.profile.util.JsonUtil;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/** Base class: centralised JSON error handling. */
public abstract class ApiServlet extends HttpServlet {
    private static final Logger log = LoggerFactory.getLogger(ApiServlet.class);

    @Override
    protected void service(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        try {
            super.service(req, resp);
        } catch (ApiException e) {
            JsonUtil.error(resp, e.status, e.getMessage());
        } catch (Exception e) {
            log.error("Unhandled error", e);
            JsonUtil.error(resp, 500, "Internal server error");
        }
    }
}
