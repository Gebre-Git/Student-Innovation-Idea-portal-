package dao;

import database.DatabaseConnection;
import model.Role;
import model.User;

import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.DriverManager;

public class UserDAOCheck {
    private static void check(boolean condition) {
        if (!condition) {
            throw new AssertionError();
        }
    }

    public static void main(String[] args) throws Exception {
        Path databaseFile = Files.createTempFile("user-dao-check-", ".db");
        Files.deleteIfExists(databaseFile);
        try (var connection = DriverManager.getConnection("jdbc:sqlite:" + databaseFile);
             var statement = connection.createStatement()) {
            statement.execute("""
                    CREATE TABLE users (
                        user_id INTEGER PRIMARY KEY AUTOINCREMENT,
                        full_name VARCHAR(100) NOT NULL,
                        email VARCHAR(255) NOT NULL UNIQUE,
                        password_hash VARCHAR(255) NOT NULL,
                        role VARCHAR(10) NOT NULL,
                        created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
                    )
                    """);
            statement.execute("""
                    INSERT INTO users (full_name, email, password_hash, role)
                    VALUES ('Legacy User', 'legacy@example.test', 'legacy-hash', 'STUDENT')
                    """);
        }
        System.setProperty("portal.database.url", "jdbc:sqlite:" + databaseFile);

        try {
            DatabaseConnection.initialize();
            DatabaseConnection.initialize();
            UserDAO users = new UserDAO();
            User legacy = users.findByEmail("legacy@example.test").orElseThrow();
            check(legacy.getBio().isEmpty());
            check(legacy.getDepartment().equals("Other"));
            check(users.saveUser(new User("Student User", "student@example.test", "hash", Role.STUDENT)));
            check(users.saveUser(new User("Admin User", "admin@example.test", "hash", Role.ADMIN)));
            check(users.findAll().size() == 3);
            int studentId = users.findByEmail("student@example.test").orElseThrow().getUserId();
            check(users.updateProfile(studentId, "Updated Student", "Working on robotics.",
                    "AI", "updated-password-hash"));
            User updated = users.findById(studentId).orElseThrow();
            check(updated.getFullName().equals("Updated Student"));
            check(updated.getBio().equals("Working on robotics."));
            check(updated.getDepartment().equals("AI"));
            check(updated.getPasswordHash().equals("updated-password-hash"));
            check(!users.updateProfile(studentId, "Updated Student", "Bio", "Unknown department", null));
            check(users.findById(studentId).orElseThrow().getDepartment().equals("AI"));
            check(users.updateRole(studentId, Role.HELPER));
            check(users.findById(studentId).orElseThrow().getRole() == Role.HELPER);
            check(users.findByEmail("student@example.test").orElseThrow().getRole() == Role.HELPER);
            check(!users.updateRole(0, Role.ADMIN));
            check(!users.updateRole(studentId, null));
            check(!users.updateRole(999, Role.ADMIN));

            System.out.println("User DAO checks passed");
        } finally {
            Files.deleteIfExists(databaseFile);
        }
    }
}
