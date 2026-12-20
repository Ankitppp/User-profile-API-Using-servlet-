package com.example.profile.filter;

import com.example.profile.model.User;

import java.time.Instant;
import java.time.OffsetDateTime;

public class CachedAuth {
    public long id;
    public String username;
    public String email;
    public String fullName;
    public OffsetDateTime createdAt;
    public OffsetDateTime updatedAt;
    public String fingerprint;

    public CachedAuth() {}

    public static CachedAuth from(User u, String fingerprint) {
        CachedAuth c = new CachedAuth();
        c.id = u.id;
        c.username = u.username;
        c.email = u.email;
        c.fullName = u.fullName;
        c.createdAt = u.createdAt;
        c.updatedAt = u.updatedAt;
        c.fingerprint = fingerprint;
        return c;
    }

    public User toUser() {
        User u = new User();     // adjust if User has no no-arg constructor
        u.id = id;
        u.username = username;
        u.email = email;
        u.fullName = fullName;
        u.createdAt = createdAt;
        u.updatedAt = updatedAt;
        u.passwordHash = null;   // deliberately not cached
        return u;
    }

}
