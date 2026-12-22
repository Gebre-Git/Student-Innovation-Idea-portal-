package dao;

import database.DatabaseConnection;
import model.Role;
import model.User;

import java.nio.file.Files;
import java.nio.file.Path;

public class UserDAOCheck {
    private static void check(boolean condition) {
        if (!condition) {
            throw new AssertionError();
        }
    }

    public static void main(String[] args) throws Exception {
        Path databaseFile = Files.createTempFile("user-dao-check-", ".db");
        Files.deleteIfExists(databaseFile);
        System.setProperty("portal.database.url", "jdbc:sqlite:" + databaseFile);

        try {
            DatabaseConnection.initialize();
            UserDAO users = new UserDAO();
            check(users.saveUser(new User("Student User", "student@example.test", "hash", Role.STUDENT)));
            check(users.saveUser(new User("Admin User", "admin@example.test", "hash", Role.ADMIN)));
            check(users.findAll().size() == 2);
            int studentId = users.findByEmail("student@example.test").orElseThrow().getUserId();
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
