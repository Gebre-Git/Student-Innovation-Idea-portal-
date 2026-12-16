package dao;

import database.DatabaseConnection;
import model.Idea;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Types;
import java.time.LocalDateTime;
import java.util.Optional;

public class IdeaDAO {
    public boolean saveIdea(Idea idea) throws SQLException {
        if (idea == null || !idea.isValid() || idea.getIdeaId() != 0) {
            return false;
        }

        String sql = """
                INSERT INTO ideas (
                    title, description, category_id, submitted_by_user_id,
                    helper_id, reviewed_by_admin_id, status
                )
                VALUES (?, ?, ?, ?, ?, ?, ?)
                """;
        try (Connection connection = DatabaseConnection.connect();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, idea.getTitle());
            statement.setString(2, idea.getDescription());
            statement.setInt(3, idea.getCategoryId());
            statement.setInt(4, idea.getSubmittedByUserId());
            setNullableInteger(statement, 5, idea.getHelperId());
            setNullableInteger(statement, 6, idea.getReviewedByAdminId());
            statement.setString(7, idea.getStatus());
            return statement.executeUpdate() == 1;
        }
    }

    public Optional<Idea> findById(int ideaId) throws SQLException {
        if (ideaId <= 0) {
            throw new IllegalArgumentException("Idea ID must be positive.");
        }

        String sql = """
                SELECT idea_id, title, description, category_id, submitted_by_user_id,
                       helper_id, reviewed_by_admin_id, status, created_at, updated_at
                FROM ideas
                WHERE idea_id = ?
                """;
        try (Connection connection = DatabaseConnection.connect();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setInt(1, ideaId);
            try (ResultSet rows = statement.executeQuery()) {
                if (!rows.next()) {
                    return Optional.empty();
                }

                return Optional.of(new Idea(
                        rows.getInt("idea_id"),
                        rows.getString("title"),
                        rows.getString("description"),
                        rows.getInt("category_id"),
                        rows.getInt("submitted_by_user_id"),
                        getNullableInteger(rows, "helper_id"),
                        getNullableInteger(rows, "reviewed_by_admin_id"),
                        rows.getString("status"),
                        toLocalDateTime(rows.getString("created_at")),
                        toLocalDateTime(rows.getString("updated_at"))
                ));
            }
        }
    }

    private static void setNullableInteger(PreparedStatement statement, int index, Integer value)
            throws SQLException {
        if (value == null) {
            statement.setNull(index, Types.INTEGER);
        } else {
            statement.setInt(index, value);
        }
    }

    private static Integer getNullableInteger(ResultSet rows, String column) throws SQLException {
        int value = rows.getInt(column);
        return rows.wasNull() ? null : value;
    }

    private static LocalDateTime toLocalDateTime(String value) {
        return LocalDateTime.parse(value.replace(' ', 'T'));
    }
}
