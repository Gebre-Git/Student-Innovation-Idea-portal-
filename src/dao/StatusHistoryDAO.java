package dao;

import database.DatabaseConnection;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.SQLException;
import java.sql.Types;
import java.util.Set;

public class StatusHistoryDAO {
    private static final Set<String> VALID_STATUSES = Set.of(
            "SUBMITTED", "UNDER_REVIEW", "APPROVED", "REJECTED");

    public boolean recordStatusChange(
            int ideaId, String oldStatus, String newStatus, Integer adminId) throws SQLException {
        if (ideaId <= 0 || !isValidStatus(newStatus)
                || (oldStatus != null && !isValidStatus(oldStatus))
                || (adminId != null && adminId <= 0)) {
            return false;
        }

        String sql = """
                INSERT INTO status_history (idea_id, old_status, new_status, admin_id)
                VALUES (?, ?, ?, ?)
                """;
        try (Connection connection = DatabaseConnection.connect();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setInt(1, ideaId);
            statement.setString(2, oldStatus);
            statement.setString(3, newStatus);
            if (adminId == null) {
                statement.setNull(4, Types.INTEGER);
            } else {
                statement.setInt(4, adminId);
            }
            return statement.executeUpdate() == 1;
        }
    }

    private static boolean isValidStatus(String status) {
        return status != null && VALID_STATUSES.contains(status);
    }
}
