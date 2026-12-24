package model;

import java.time.LocalDateTime;
import java.util.List;

public class User {
    public static final List<String> DEPARTMENTS = List.of(
            "Space Science",
            "AI",
            "Electrical Engineering",
            "Mechanical Engineering",
            "Biotechnology",
            "Nuclear Engineering",
            "Other"
    );

    private final int userId;
    private final String fullName;
    private final String email;
    private final String passwordHash;
    private final Role role;
    private final LocalDateTime createdAt;
    private final String bio;
    private final String department;

    public User(String fullName, String email, String passwordHash, Role role) {
        this(0, fullName, email, passwordHash, role, null, "", "Other");
    }

    public User(int userId, String fullName, String email, String passwordHash,
                Role role, LocalDateTime createdAt) {
        this(userId, fullName, email, passwordHash, role, createdAt, "", "Other");
    }

    public User(int userId, String fullName, String email, String passwordHash,
                Role role, LocalDateTime createdAt, String bio, String department) {
        this.userId = userId;
        this.fullName = fullName;
        this.email = email;
        this.passwordHash = passwordHash;
        this.role = role;
        this.createdAt = createdAt;
        this.bio = bio;
        this.department = department;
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
    public String getBio() { return bio; }
    public String getDepartment() { return department; }
}