package com.example.profile.model;

import java.time.OffsetDateTime;

public class User {
    public long id;
    public String username;
    public String passwordHash;
    public String email;
    public String fullName;
    public OffsetDateTime createdAt;
    public OffsetDateTime updatedAt;
}
