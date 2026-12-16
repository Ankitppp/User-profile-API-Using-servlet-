package com.example.profile.util;

import java.util.regex.Pattern;

public final class Validation {
    private static final Pattern USERNAME = Pattern.compile("^[A-Za-z0-9_.-]{3,50}$");
    private static final Pattern EMAIL = Pattern.compile("^[^@\\s]+@[^@\\s]+\\.[^@\\s]+$");
    private Validation() {}

    public static void username(String v) {
        if (v == null || !USERNAME.matcher(v).matches())
            throw new ApiException(400, "username must be 3-50 chars: letters, digits, _ . -");
    }
    public static void password(String v) {

        if (v == null || v.length() < 8 || v.length() > 72)
            throw new ApiException(400, "password must be 8-72 characters");
    }
    public static void email(String v) {
        if (v == null || v.length() > 255 || !EMAIL.matcher(v).matches())
            throw new ApiException(400, "a valid email is required");
    }
    public static void fullName(String v) {
        if (v != null && v.length() > 100) throw new ApiException(400, "fullName max length is 100");
    }
}
