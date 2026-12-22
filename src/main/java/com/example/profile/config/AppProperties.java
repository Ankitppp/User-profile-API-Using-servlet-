package com.example.profile.config;

public class AppProperties {

    public static String get(String key, String defaultValue) {
        String value = System.getenv(key);

        return value == null || value.isBlank()
                ? defaultValue
                : value;
    }

    public static int getInt(String key, int defaultValue) {
        return Integer.parseInt(
                get(key, String.valueOf(defaultValue))
        );
    }
}
