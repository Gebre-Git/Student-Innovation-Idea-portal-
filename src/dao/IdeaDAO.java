package dao;

import database.DatabaseConnection;
import model.Idea;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Types;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.OptionalInt;

public class IdeaDAO {
    public boolean saveIdea(Idea idea) throws SQLException {
        return saveIdeaAndReturnId(idea).isPresent();
    }

    public OptionalInt saveIdeaAndReturnId(Idea idea) throws SQLException {
        if (idea == null || !idea.isValid() || idea.getIdeaId() != 0) {
            return OptionalInt.empty();
        }

        String sql = """
                INSERT INTO ideas (
                    title, description, category_id, submitted_by_user_id,
                    helper_id, reviewed_by_admin_id, status
                )
                VALUES (?, ?, ?, ?, ?, ?, ?)
                """;
        try (Connection connection = DatabaseConnection.connect()) {
            connection.setAutoCommit(false);
            try {
                try (PreparedStatement statement = connection.prepareStatement(sql)) {
                    statement.setString(1, idea.getTitle());
                    statement.setString(2, idea.getDescription());
                    statement.setInt(3, idea.getCategoryId());
                    statement.setInt(4, idea.getSubmittedByUserId());
                    setNullableInteger(statement, 5, idea.getHelperId());
                    setNullableInteger(statement, 6, idea.getReviewedByAdminId());
                    statement.setString(7, idea.getStatus());
                    if (statement.executeUpdate() != 1) {
                        connection.rollback();
                        return OptionalInt.empty();
                    }
                }
                int ideaId;
                try (Statement query = connection.createStatement();
                     ResultSet row = query.executeQuery("SELECT last_insert_rowid()")) {
                    if (!row.next()) {
                        connection.rollback();
                        return OptionalInt.empty();
                    }
                    ideaId = row.getInt(1);
                }
                try (PreparedStatement history = connection.prepareStatement("""
                        INSERT INTO status_history (idea_id, old_status, new_status, admin_id)
                        VALUES (?, NULL, ?, ?)
                        """)) {
                    history.setInt(1, ideaId);
                    history.setString(2, idea.getStatus());
                    setNullableInteger(history, 3, idea.getReviewedByAdminId());
                    if (history.executeUpdate() != 1) {
                        connection.rollback();
                        return OptionalInt.empty();
                    }
                }
                connection.commit();
                return OptionalInt.of(ideaId);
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
                return Optional.of(mapIdea(rows));
            }
        }
    }

    public List<Idea> findAll() throws SQLException {
        // Show recent ideas first and use the ID to keep equal timestamps in a stable order.
        String sql = """
                SELECT idea_id, title, description, category_id, submitted_by_user_id,
                       helper_id, reviewed_by_admin_id, status, created_at, updated_at
                FROM ideas
                ORDER BY created_at DESC, idea_id DESC
                """;
        return queryIdeas(sql, null);
    }

    public List<Idea> findBySubmitterId(int submitterId) throws SQLException {
        if (submitterId <= 0) {
            throw new IllegalArgumentException("Submitter ID must be positive.");
        }

        // Keep a student's newest submissions at the top, with a stable tie-breaker.
        String sql = """
                SELECT idea_id, title, description, category_id, submitted_by_user_id,
                       helper_id, reviewed_by_admin_id, status, created_at, updated_at
                FROM ideas
                WHERE submitted_by_user_id = ?
                ORDER BY created_at DESC, idea_id DESC
                """;
        return queryIdeas(sql, submitterId);
    }

    public List<Idea> findByCategoryId(int categoryId) throws SQLException {
        if (categoryId <= 0) {
            throw new IllegalArgumentException("Category ID must be positive.");
        }

        // Keep category results consistent with the main idea list.
        String sql = """
                SELECT idea_id, title, description, category_id, submitted_by_user_id,
                       helper_id, reviewed_by_admin_id, status, created_at, updated_at
                FROM ideas
                WHERE category_id = ?
                ORDER BY created_at DESC, idea_id DESC
                """;
        return queryIdeas(sql, categoryId);
    }

    public boolean updateIdeaDetails(Idea idea) throws SQLException {
        if (idea == null || !idea.isValid() || idea.getIdeaId() <= 0) {
            return false;
        }

        String sql = """
                UPDATE ideas
                SET title = ?, description = ?, category_id = ?, updated_at = CURRENT_TIMESTAMP
                WHERE idea_id = ?
                """;
        try (Connection connection = DatabaseConnection.connect();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, idea.getTitle());
            statement.setString(2, idea.getDescription());
            statement.setInt(3, idea.getCategoryId());
            statement.setInt(4, idea.getIdeaId());
            return statement.executeUpdate() == 1;
        }
    }

    public boolean updateHelperId(int ideaId, int helperId) throws SQLException {
        if (ideaId <= 0 || helperId <= 0) {
            return false;
        }

        String sql = """
                UPDATE ideas
                SET helper_id = ?, updated_at = CURRENT_TIMESTAMP
                WHERE idea_id = ?
                """;
        try (Connection connection = DatabaseConnection.connect();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setInt(1, helperId);
            statement.setInt(2, ideaId);
            return statement.executeUpdate() == 1;
        }
    }

    private List<Idea> queryIdeas(String sql, Integer parameter) throws SQLException {
        List<Idea> ideas = new ArrayList<>();
        try (Connection connection = DatabaseConnection.connect();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            if (parameter != null) {
                statement.setInt(1, parameter);
            }
            try (ResultSet rows = statement.executeQuery()) {
                while (rows.next()) {
                    ideas.add(mapIdea(rows));
                }
            }
        }
        return ideas;
    }

    private static Idea mapIdea(ResultSet rows) throws SQLException {
        return new Idea(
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
        );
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
