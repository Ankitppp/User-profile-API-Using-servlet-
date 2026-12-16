package com.example.profile.util;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.util.Map;

public final class JsonUtil {
    private static final ObjectMapper MAPPER = new ObjectMapper().findAndRegisterModules();
    private JsonUtil() {}

    public static JsonNode readBody(HttpServletRequest req) {
        try {
            JsonNode n = MAPPER.readTree(req.getInputStream());
            if (n == null || !n.isObject()) throw new ApiException(400, "Request body must be a JSON object");
            return n;
        } catch (IOException e) {
            System.out.println(">>> Error reading JSON body: " + e.getMessage());
            throw new ApiException(400, "Malformed JSON body");
        }
    }

    public static void write(HttpServletResponse resp, int status, Object body) throws IOException {
        resp.setStatus(status);
        resp.setContentType("application/json");
        resp.setCharacterEncoding("UTF-8");
        MAPPER.writeValue(resp.getWriter(), body);
    }

    public static void error(HttpServletResponse resp, int status, String message) throws IOException {
        write(resp, status, Map.of("error", message));
    }

    /** Returns trimmed text of a field, or null if missing / not text. */
    public static String text(JsonNode n, String field) {
        JsonNode v = n.get(field);
        return v != null && v.isTextual() ? v.asText().trim() : null;
    }
}
