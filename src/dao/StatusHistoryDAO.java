package dao;

import database.DatabaseConnection;
import model.IdeaStatus;
import model.StatusHistory;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Types;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public class StatusHistoryDAO {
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

    public boolean recordStatusChange(StatusHistory history) throws SQLException {
        if (history == null || !history.isValid() || history.getHistoryId() != 0) {
            return false;
        }

        return recordStatusChange(
                history.getIdeaId(),
                history.getOldStatus() == null ? null : history.getOldStatus().name(),
                history.getNewStatus().name(),
                history.getAdminId());
    }

    public List<StatusHistory> findByIdeaId(int ideaId) throws SQLException {
        if (ideaId <= 0) {
            throw new IllegalArgumentException("Idea ID must be positive.");
        }

        // Present the lifecycle from first event to latest, with a stable tie-breaker.
        String sql = """
                SELECT history_id, idea_id, old_status, new_status, admin_id, changed_at
                FROM status_history
                WHERE idea_id = ?
                ORDER BY changed_at, history_id
                """;
        List<StatusHistory> history = new ArrayList<>();
        try (Connection connection = DatabaseConnection.connect();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setInt(1, ideaId);
            try (ResultSet rows = statement.executeQuery()) {
                while (rows.next()) {
                    history.add(mapHistory(rows));
                }
            }
        }
        return history;
    }

    public Optional<StatusHistory> findLatestByIdeaId(int ideaId) throws SQLException {
        if (ideaId <= 0) {
            throw new IllegalArgumentException("Idea ID must be positive.");
        }

        String sql = """
                SELECT history_id, idea_id, old_status, new_status, admin_id, changed_at
                FROM status_history
                WHERE idea_id = ?
                ORDER BY changed_at DESC, history_id DESC
                LIMIT 1
                """;
        try (Connection connection = DatabaseConnection.connect();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setInt(1, ideaId);
            try (ResultSet rows = statement.executeQuery()) {
                return rows.next() ? Optional.of(mapHistory(rows)) : Optional.empty();
            }
        }
    }

    private static StatusHistory mapHistory(ResultSet rows) throws SQLException {
        String oldStatus = rows.getString("old_status");
        return new StatusHistory(
                rows.getInt("history_id"),
                rows.getInt("idea_id"),
                oldStatus == null ? null : IdeaStatus.valueOf(oldStatus),
                IdeaStatus.valueOf(rows.getString("new_status")),
                getNullableInteger(rows, "admin_id"),
                LocalDateTime.parse(rows.getString("changed_at").replace(' ', 'T'))
        );
    }

    private static Integer getNullableInteger(ResultSet rows, String column) throws SQLException {
        int value = rows.getInt(column);
        return rows.wasNull() ? null : value;
    }

    private static boolean isValidStatus(String status) {
        if (status == null) {
            return false;
        }
        try {
            IdeaStatus.valueOf(status);
            return true;
        } catch (IllegalArgumentException e) {
            return false;
        }
    }
}
