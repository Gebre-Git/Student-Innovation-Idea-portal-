package dao;

import database.DatabaseConnection;
import model.TeamMember;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

public class IdeaMemberDAO {
    public boolean saveMember(TeamMember member) throws SQLException {
        if (member == null || member.getIdeaId() <= 0 || member.getUserId() <= 0
                || (member.getTeamRole() != null && member.getTeamRole().length() > 50)) {
            return false;
        }

        String sql = """
                INSERT INTO idea_members (idea_id, user_id, team_role, joined_at)
                VALUES (?, ?, ?, COALESCE(?, CURRENT_TIMESTAMP))
                """;
        try (Connection connection = DatabaseConnection.connect();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setInt(1, member.getIdeaId());
            statement.setInt(2, member.getUserId());
            statement.setString(3, member.getTeamRole());
            statement.setString(4, member.getJoinedAt() == null
                    ? null
                    : member.getJoinedAt().toString().replace('T', ' '));
            return statement.executeUpdate() == 1;
        }
    }

    public List<TeamMember> findByIdeaId(int ideaId) throws SQLException {
        if (ideaId <= 0) {
            throw new IllegalArgumentException("Idea ID must be positive.");
        }

        String sql = """
                SELECT idea_id, user_id, team_role, joined_at
                FROM idea_members
                WHERE idea_id = ?
                ORDER BY joined_at, user_id
                """;
        return queryMembers(sql, ideaId);
    }

    public List<TeamMember> findByUserId(int userId) throws SQLException {
        if (userId <= 0) {
            throw new IllegalArgumentException("User ID must be positive.");
        }

        String sql = """
                SELECT idea_id, user_id, team_role, joined_at
                FROM idea_members
                WHERE user_id = ?
                ORDER BY joined_at, idea_id
                """;
        return queryMembers(sql, userId);
    }

    public boolean removeMember(int ideaId, int userId) throws SQLException {
        if (ideaId <= 0 || userId <= 0) {
            throw new IllegalArgumentException("Idea and user IDs must be positive.");
        }

        String sql = "DELETE FROM idea_members WHERE idea_id = ? AND user_id = ?";
        try (Connection connection = DatabaseConnection.connect();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setInt(1, ideaId);
            statement.setInt(2, userId);
            return statement.executeUpdate() == 1;
        }
    }

    public boolean removeMemberByAssignedHelper(int ideaId, int userId, int helperId)
            throws SQLException {
        if (ideaId <= 0 || userId <= 0 || helperId <= 0) {
            return false;
        }

        String sql = """
                DELETE FROM idea_members
                WHERE idea_id = ? AND user_id = ?
                  AND EXISTS (
                      SELECT 1
                      FROM ideas i
                      JOIN users h ON h.user_id = i.helper_id AND h.role = 'HELPER'
                      JOIN users m ON m.user_id = idea_members.user_id AND m.role = 'STUDENT'
                      WHERE i.idea_id = idea_members.idea_id
                        AND i.helper_id = ?
                        AND i.submitted_by_user_id <> idea_members.user_id
                  )
                """;
        try (Connection connection = DatabaseConnection.connect();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setInt(1, ideaId);
            statement.setInt(2, userId);
            statement.setInt(3, helperId);
            return statement.executeUpdate() == 1;
        }
    }

    private List<TeamMember> queryMembers(String sql, int id) throws SQLException {
        List<TeamMember> members = new ArrayList<>();
        try (Connection connection = DatabaseConnection.connect();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setInt(1, id);
            try (ResultSet rows = statement.executeQuery()) {
                while (rows.next()) {
                    members.add(new TeamMember(
                            rows.getInt("idea_id"),
                            rows.getInt("user_id"),
                            rows.getString("team_role"),
                            LocalDateTime.parse(rows.getString("joined_at").replace(' ', 'T'))
                    ));
                }
            }
        }
        return members;
    }
}
