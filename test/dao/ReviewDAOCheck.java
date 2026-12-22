package dao;

import database.DatabaseConnection;
import model.Idea;
import model.IdeaStatus;

import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.Statement;

public class ReviewDAOCheck {
    private static void check(boolean condition) {
        if (!condition) {
            throw new AssertionError();
        }
    }

    private static void seedAccounts() throws Exception {
        try (Connection connection = DatabaseConnection.connect();
             Statement statement = connection.createStatement()) {
            statement.executeUpdate("""
                    INSERT INTO users (user_id, full_name, email, password_hash, role)
                    VALUES (1, 'Student', 'student@example.test', 'hash', 'STUDENT'),
                           (2, 'Admin', 'admin@example.test', 'hash', 'ADMIN')
                    """);
        }
    }

    public static void main(String[] args) throws Exception {
        Path databaseFile = Files.createTempFile("review-check-", ".db");
        Files.deleteIfExists(databaseFile);
        System.setProperty("portal.database.url", "jdbc:sqlite:" + databaseFile);

        try {
            DatabaseConnection.initialize();
            seedAccounts();
            IdeaDAO ideas = new IdeaDAO();
            int ideaId = ideas.saveIdeaAndReturnId(new Idea(
                    "Test idea", "Idea description", 1, 1))
                    .orElseThrow(() -> new AssertionError("Idea was not saved."));
            ReviewDAO reviews = new ReviewDAO();
            StatusHistoryDAO history = new StatusHistoryDAO();
            CommentDAO comments = new CommentDAO();

            check(history.findByIdeaId(ideaId).size() == 1);
            check(!reviews.recordStatusChange(
                    ideaId, IdeaStatus.SUBMITTED, IdeaStatus.APPROVED, 2, "Ready."));
            check(!reviews.recordStatusChange(
                    ideaId, IdeaStatus.SUBMITTED, IdeaStatus.REJECTED, 2, ""));
            check(reviews.recordStatusChange(
                    ideaId, IdeaStatus.SUBMITTED, IdeaStatus.UNDER_REVIEW, 2, ""));

            try {
                reviews.recordStatusChange(
                        ideaId, IdeaStatus.UNDER_REVIEW, IdeaStatus.APPROVED, 999, "Ready.");
                throw new AssertionError("Invalid admin unexpectedly committed a review.");
            } catch (java.sql.SQLException expected) {
                check(ideas.findById(ideaId).orElseThrow().getStatus().equals("UNDER_REVIEW"));
                check(history.findByIdeaId(ideaId).size() == 2);
                check(comments.getCommentsForIdea(ideaId).isEmpty());
            }

            check(reviews.recordStatusChange(
                    ideaId, IdeaStatus.UNDER_REVIEW, IdeaStatus.APPROVED, 2, "Ready."));
            check(!reviews.recordStatusChange(
                    ideaId, IdeaStatus.UNDER_REVIEW, IdeaStatus.REJECTED, 2, "Stale decision."));
            check(ideas.findById(ideaId).orElseThrow().getStatus().equals("APPROVED"));
            check(ideas.findById(ideaId).orElseThrow().getReviewedByAdminId() == 2);
            check(history.findByIdeaId(ideaId).size() == 3);
            check(comments.getCommentsForIdea(ideaId).size() == 1);

            System.out.println("Review DAO checks passed");
        } finally {
            Files.deleteIfExists(databaseFile);
        }
    }
}
