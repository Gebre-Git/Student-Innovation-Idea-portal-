package dao;

import database.DatabaseConnection;
import model.Comment;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

public class CommentDAO {
    public boolean saveComment(Comment comment) throws SQLException {
        if (comment == null || !comment.isValid()) {
            return false;
        }

        String sql = """
                INSERT INTO comments (idea_id, admin_id, comment_text)
                VALUES (?, ?, ?)
                """;
        try (Connection connection = DatabaseConnection.connect();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setInt(1, comment.getIdeaId());
            statement.setInt(2, comment.getAdminId());
            statement.setString(3, comment.getCommentText());
            return statement.executeUpdate() == 1;
        }
    }

    public List<Comment> getCommentsForIdea(int ideaId) throws SQLException {
        // Show feedback in the order it was added.
        String sql = """
                SELECT comment_id, idea_id, admin_id, comment_text, created_at
                FROM comments
                WHERE idea_id = ?
                ORDER BY comment_id
                """;
        List<Comment> comments = new ArrayList<>();
        try (Connection connection = DatabaseConnection.connect();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setInt(1, ideaId);
            try (ResultSet rows = statement.executeQuery()) {
                while (rows.next()) {
                    comments.add(new Comment(
                            rows.getInt("comment_id"),
                            rows.getInt("idea_id"),
                            rows.getInt("admin_id"),
                            rows.getString("comment_text"),
                            LocalDateTime.parse(rows.getString("created_at").replace(' ', 'T'))
                    ));
                }
            }
        }
        return comments;
    }
}
