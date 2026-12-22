package dao;

import database.DatabaseConnection;
import model.IdeaStatus;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.SQLException;

public class ReviewDAO {
    public boolean recordStatusChange(
            int ideaId, IdeaStatus oldStatus, IdeaStatus newStatus, int adminId, String feedback)
            throws SQLException {
        if (!isValidChange(ideaId, oldStatus, newStatus, adminId, feedback)) {
            return false;
        }

        String updateIdea = """
                UPDATE ideas
                SET status = ?, reviewed_by_admin_id = ?, updated_at = CURRENT_TIMESTAMP
                WHERE idea_id = ? AND status = ?
                """;
        String insertHistory = """
                INSERT INTO status_history (idea_id, old_status, new_status, admin_id)
                VALUES (?, ?, ?, ?)
                """;
        String insertComment = """
                INSERT INTO comments (idea_id, admin_id, comment_text)
                VALUES (?, ?, ?)
                """;
        String note = feedback == null ? "" : feedback.strip();

        try (Connection connection = DatabaseConnection.connect()) {
            connection.setAutoCommit(false);
            try {
                try (PreparedStatement statement = connection.prepareStatement(updateIdea)) {
                    statement.setString(1, newStatus.name());
                    statement.setInt(2, adminId);
                    statement.setInt(3, ideaId);
                    statement.setString(4, oldStatus.name());
                    if (statement.executeUpdate() != 1) {
                        connection.rollback();
                        return false;
                    }
                }

                try (PreparedStatement statement = connection.prepareStatement(insertHistory)) {
                    statement.setInt(1, ideaId);
                    statement.setString(2, oldStatus.name());
                    statement.setString(3, newStatus.name());
                    statement.setInt(4, adminId);
                    statement.executeUpdate();
                }

                if (!note.isEmpty()) {
                    try (PreparedStatement statement = connection.prepareStatement(insertComment)) {
                        statement.setInt(1, ideaId);
                        statement.setInt(2, adminId);
                        statement.setString(3, note);
                        statement.executeUpdate();
                    }
                }

                connection.commit();
                return true;
            } catch (SQLException e) {
                try {
                    connection.rollback();
                } catch (SQLException rollbackError) {
                    e.addSuppressed(rollbackError);
                }
                throw e;
            }
        }
    }

    private static boolean isValidChange(
            int ideaId, IdeaStatus oldStatus, IdeaStatus newStatus, int adminId, String feedback) {
        if (ideaId <= 0 || adminId <= 0 || oldStatus == null || newStatus == null
                || (newStatus == IdeaStatus.REJECTED && (feedback == null || feedback.strip().isEmpty()))) {
            return false;
        }
        return (oldStatus == IdeaStatus.SUBMITTED && newStatus == IdeaStatus.UNDER_REVIEW)
                || (oldStatus == IdeaStatus.UNDER_REVIEW
                && (newStatus == IdeaStatus.APPROVED || newStatus == IdeaStatus.REJECTED));
    }
}
