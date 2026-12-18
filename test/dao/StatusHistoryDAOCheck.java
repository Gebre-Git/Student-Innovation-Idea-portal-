package dao;

import database.DatabaseConnection;
import model.IdeaStatus;
import model.StatusHistory;

import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.Statement;
import java.util.List;

public class StatusHistoryDAOCheck {
    private static void check(boolean condition) {
        if (!condition) {
            throw new AssertionError();
        }
    }

    private static void seed() throws Exception {
        try (Connection connection = DatabaseConnection.connect();
             Statement statement = connection.createStatement()) {
            statement.executeUpdate("""
                    INSERT INTO users (user_id, full_name, email, password_hash, role)
                    VALUES (1, 'Student', 'student@example.test', 'hash', 'STUDENT'),
                           (2, 'Admin', 'admin@example.test', 'hash', 'ADMIN')
                    """);
            statement.executeUpdate("""
                    INSERT INTO ideas (
                        idea_id, title, description, category_id, submitted_by_user_id
                    )
                    VALUES (1, 'Test idea', 'Idea description', 1, 1)
                    """);
        }
    }

    public static void main(String[] args) throws Exception {
        Path databaseFile = Files.createTempFile("status-history-check-", ".db");
        Files.deleteIfExists(databaseFile);
        System.setProperty("portal.database.url", "jdbc:sqlite:" + databaseFile);

        try {
            DatabaseConnection.initialize();
            seed();

            StatusHistoryDAO dao = new StatusHistoryDAO();
            check(dao.recordStatusChange(
                    new StatusHistory(1, null, IdeaStatus.SUBMITTED, null)));
            check(dao.recordStatusChange(1, "SUBMITTED", "UNDER_REVIEW", 2));
            check(dao.recordStatusChange(
                    new StatusHistory(1, IdeaStatus.UNDER_REVIEW, IdeaStatus.APPROVED, 2)));
            check(!dao.recordStatusChange(1, "INVALID", "APPROVED", 2));

            List<StatusHistory> history = dao.findByIdeaId(1);
            check(history.size() == 3);
            check(history.get(0).getOldStatus() == null);
            check(history.get(0).getNewStatus() == IdeaStatus.SUBMITTED);
            check(history.get(0).getAdminId() == null);
            check(history.get(1).getNewStatus() == IdeaStatus.UNDER_REVIEW);
            check(history.get(2).getNewStatus() == IdeaStatus.APPROVED);
            check(dao.findLatestByIdeaId(1).orElseThrow().getNewStatus() == IdeaStatus.APPROVED);
            check(dao.findByIdeaId(2).isEmpty());
            check(dao.findLatestByIdeaId(2).isEmpty());

            System.out.println("Status history checks passed");
        } finally {
            Files.deleteIfExists(databaseFile);
        }
    }
}
