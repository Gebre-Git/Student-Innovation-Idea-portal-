package model;

import java.time.LocalDateTime;

public class User {
    private final int userId;
    private final String fullName;
    private final String email;
    private final String passwordHash;
    private final Role role;
    private final LocalDateTime createdAt;

    public User(String fullName, String email, String passwordHash, Role role) {
        this(0, fullName, email, passwordHash, role, null);
    }

    public User(int userId, String fullName, String email, String passwordHash,
                Role role, LocalDateTime createdAt) {
        this.userId = userId;
        this.fullName = fullName;
        this.email = email;
        this.passwordHash = passwordHash;
        this.role = role;
        this.createdAt = createdAt;
    }

    public boolean isValid() {
        return userId >= 0
                && fullName != null && !fullName.trim().isEmpty()
                && email != null && !email.trim().isEmpty()
                && passwordHash != null && !passwordHash.trim().isEmpty()
                && role != null;
    }

    public int getUserId() { return userId; }
    public String getFullName() { return fullName; }
    public String getEmail() { return email; }
    public String getPasswordHash() { return passwordHash; }
    public Role getRole() { return role; }
    public LocalDateTime getCreatedAt() { return createdAt; }
}