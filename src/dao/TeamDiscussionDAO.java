package dao;

import database.DatabaseConnection;
import model.Role;
import model.TeamDiscussionMessage;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

public class TeamDiscussionDAO {
    public boolean postMessage(int ideaId, int authorUserId, String message) throws SQLException {
        if (ideaId <= 0 || authorUserId <= 0 || message == null
                || message.isBlank() || message.strip().length() > 4000) {
            return false;
        }

        String sql = """
                INSERT INTO team_discussion_messages (idea_id, author_user_id, message_text)
                SELECT i.idea_id, u.user_id, ?
                FROM ideas i
                JOIN users u ON u.user_id = ?
                WHERE i.idea_id = ?
                  AND (
                      (u.role = 'STUDENT' AND (
                          i.submitted_by_user_id = u.user_id
                          OR EXISTS (
                              SELECT 1 FROM idea_members m
                              WHERE m.idea_id = i.idea_id AND m.user_id = u.user_id
                          )
                      ))
                      OR (u.role = 'HELPER' AND i.helper_id = u.user_id)
                  )
                """;
        try (Connection connection = DatabaseConnection.connect();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, message.strip());
            statement.setInt(2, authorUserId);
            statement.setInt(3, ideaId);
            return statement.executeUpdate() == 1;
        }
    }

    public List<TeamDiscussionMessage> findByIdeaId(int ideaId) throws SQLException {
        if (ideaId <= 0) {
            throw new IllegalArgumentException("Idea ID must be positive.");
        }

        // Keep the thread in conversation order; message_id resolves equal timestamps.
        String sql = """
                SELECT d.idea_id, d.author_user_id, u.full_name, u.role,
                       d.message_text, d.created_at
                FROM team_discussion_messages d
                JOIN users u ON u.user_id = d.author_user_id
                WHERE d.idea_id = ?
                ORDER BY d.created_at, d.message_id
                """;
        List<TeamDiscussionMessage> messages = new ArrayList<>();
        try (Connection connection = DatabaseConnection.connect();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setInt(1, ideaId);
            try (ResultSet rows = statement.executeQuery()) {
                while (rows.next()) {
                    messages.add(new TeamDiscussionMessage(
                            rows.getInt("idea_id"),
                            rows.getInt("author_user_id"),
                            rows.getString("full_name"),
                            Role.valueOf(rows.getString("role")),
                            rows.getString("message_text"),
                            LocalDateTime.parse(rows.getString("created_at").replace(' ', 'T'))
                    ));
                }
            }
        }
        return messages;
    }
}
