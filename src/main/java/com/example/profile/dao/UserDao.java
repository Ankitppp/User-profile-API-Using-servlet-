package com.example.profile.dao;

import com.example.profile.model.User;
import java.sql.*;
import java.util.Optional;
import javax.sql.DataSource;

public class UserDao {
    private final DataSource ds;

    public UserDao(DataSource ds) { this.ds = ds; }

    /** Throws SQLException with SQLState 23505 on duplicate username/email. */
    public void insert(String username, String hash, String email, String fullName) throws SQLException {
        String sql = "INSERT INTO users (username, password_hash, email, full_name) VALUES (?,?,?,?)";
        try (Connection c = ds.getConnection(); PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setString(1, username);
            ps.setString(2, hash);
            ps.setString(3, email);
            ps.setString(4, fullName);
            ps.executeUpdate();
        }
    }

    public Optional<User> findByUsername(String username) throws SQLException {
        String sql = "SELECT * FROM users WHERE username = ?";
        try (Connection c = ds.getConnection(); PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setString(1, username);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? Optional.of(map(rs)) : Optional.empty();
            }
        }
    }

    /** Updates email/full_name; passwordHash may be null to keep the existing one. */
    public void update(long id, String email, String fullName, String passwordHash) throws SQLException {
        String sql = """
            UPDATE users SET email = ?, full_name = ?,
                   password_hash = COALESCE(?, password_hash), updated_at = now()
            WHERE id = ?""";
        try (Connection c = ds.getConnection(); PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setString(1, email);
            ps.setString(2, fullName);
            ps.setString(3, passwordHash);
            ps.setLong(4, id);
            ps.executeUpdate();
        }
    }

    public void delete(long id) throws SQLException {
        try (Connection c = ds.getConnection();
             PreparedStatement ps = c.prepareStatement("DELETE FROM users WHERE id = ?")) {
            ps.setLong(1, id);
            ps.executeUpdate();
        }
    }

    private User map(ResultSet rs) throws SQLException {
        User u = new User();
        u.id = rs.getLong("id");
        u.username = rs.getString("username");
        u.passwordHash = rs.getString("password_hash");
        u.email = rs.getString("email");
        u.fullName = rs.getString("full_name");
        u.createdAt = rs.getObject("created_at", java.time.OffsetDateTime.class);
        u.updatedAt = rs.getObject("updated_at", java.time.OffsetDateTime.class);
        return u;
    }
}
