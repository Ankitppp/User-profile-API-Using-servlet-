package com.example.profile.filter;

import com.example.profile.model.User;
import jakarta.servlet.*;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.util.UUID;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.slf4j.MDC;

/**
 * Logs every API request: id, method, URI, client IP, authenticated user, status, duration.
 * Deliberately never logs bodies or the Authorization header (they contain passwords).
 */
public class RequestLoggingFilter implements Filter {
    private static final Logger log = LoggerFactory.getLogger("api.requests");


    @Override
    public void doFilter(ServletRequest request, ServletResponse response, FilterChain chain)
            throws IOException, ServletException {
        HttpServletRequest req = (HttpServletRequest) request;
        HttpServletResponse resp = (HttpServletResponse) response;

        String requestId = UUID.randomUUID().toString().substring(0, 8);
        MDC.put("requestId", requestId);
        long start = System.nanoTime();
        Throwable failure = null;
        try {
            chain.doFilter(request, response);
        } catch (IOException | ServletException | RuntimeException e) {
            failure = e;
            throw e;
        } finally {
            long ms = (System.nanoTime() - start) / 1_000_000;
            User u = (User) req.getAttribute(AuthFilter.ATTR_USER);
            String query = req.getQueryString() == null ? "" : "?" + req.getQueryString();
            int status = failure != null ? 500 : resp.getStatus();
            log.info("reqId={} {} {}{} ip={} user={} status={} time={}ms",
                    requestId, req.getMethod(), req.getRequestURI(), query,
                    req.getRemoteAddr(), u == null ? "-" : u.username, status, ms);
            MDC.clear();
        }
    }
}
