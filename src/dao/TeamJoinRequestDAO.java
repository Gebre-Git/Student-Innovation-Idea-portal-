package dao;

import database.DatabaseConnection;
import model.TeamJoinRequest;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

public class TeamJoinRequestDAO {
    public boolean requestToJoin(int ideaId, int userId) throws SQLException {
        if (ideaId <= 0 || userId <= 0) {
            return false;
        }

        String sql = """
                INSERT INTO team_join_requests (idea_id, user_id, status)
                SELECT i.idea_id, u.user_id, 'PENDING'
                FROM ideas i
                JOIN users u ON u.user_id = ?
                WHERE i.idea_id = ?
                  AND i.submitted_by_user_id <> u.user_id
                  AND u.role = 'STUDENT'
                  AND NOT EXISTS (
                      SELECT 1 FROM idea_members m
                      WHERE m.idea_id = i.idea_id AND m.user_id = u.user_id
                  )
                ON CONFLICT (idea_id, user_id) DO UPDATE SET
                    status = 'PENDING',
                    requested_at = CURRENT_TIMESTAMP,
                    decided_at = NULL
                WHERE team_join_requests.status IN ('REJECTED', 'APPROVED')
                """;
        try (Connection connection = DatabaseConnection.connect();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setInt(1, userId);
            statement.setInt(2, ideaId);
            return statement.executeUpdate() == 1;
        }
    }

    public boolean inviteByAssignedHelper(int ideaId, int studentId, int helperId)
            throws SQLException {
        if (ideaId <= 0 || studentId <= 0 || helperId <= 0 || studentId == helperId) {
            return false;
        }

        String sql = """
                INSERT INTO team_join_requests (idea_id, user_id, status)
                SELECT i.idea_id, s.user_id, 'PENDING'
                FROM ideas i
                JOIN users h ON h.user_id = i.helper_id AND h.role = 'HELPER'
                JOIN users s ON s.user_id = ? AND s.role = 'STUDENT'
                WHERE i.idea_id = ?
                  AND i.helper_id = ?
                  AND i.submitted_by_user_id <> s.user_id
                  AND NOT EXISTS (
                      SELECT 1 FROM idea_members m
                      WHERE m.idea_id = i.idea_id AND m.user_id = s.user_id
                  )
                ON CONFLICT (idea_id, user_id) DO UPDATE SET
                    status = 'PENDING',
                    requested_at = CURRENT_TIMESTAMP,
                    decided_at = NULL
                WHERE team_join_requests.status IN ('REJECTED', 'APPROVED')
                """;
        try (Connection connection = DatabaseConnection.connect();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setInt(1, studentId);
            statement.setInt(2, ideaId);
            statement.setInt(3, helperId);
            return statement.executeUpdate() == 1;
        }
    }

    public Optional<TeamJoinRequest.Status> findStatus(int ideaId, int userId) throws SQLException {
        if (ideaId <= 0 || userId <= 0) {
            throw new IllegalArgumentException("Idea and user IDs must be positive.");
        }

        String sql = """
                SELECT status FROM team_join_requests
                WHERE idea_id = ? AND user_id = ?
                """;
        try (Connection connection = DatabaseConnection.connect();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setInt(1, ideaId);
            statement.setInt(2, userId);
            try (ResultSet rows = statement.executeQuery()) {
                return rows.next()
                        ? Optional.of(TeamJoinRequest.Status.valueOf(rows.getString("status")))
                        : Optional.empty();
            }
        }
    }

    public Map<Integer, TeamJoinRequest.Status> findStatusesByUserId(int userId) throws SQLException {
        if (userId <= 0) {
            throw new IllegalArgumentException("User ID must be positive.");
        }

        String sql = "SELECT idea_id, status FROM team_join_requests WHERE user_id = ?";
        Map<Integer, TeamJoinRequest.Status> statuses = new HashMap<>();
        try (Connection connection = DatabaseConnection.connect();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setInt(1, userId);
            try (ResultSet rows = statement.executeQuery()) {
                while (rows.next()) {
                    statuses.put(rows.getInt("idea_id"),
                            TeamJoinRequest.Status.valueOf(rows.getString("status")));
                }
            }
        }
        return statuses;
    }

    public Map<Integer, TeamJoinRequest.Status> findStatusesByIdeaId(int ideaId) throws SQLException {
        if (ideaId <= 0) {
            throw new IllegalArgumentException("Idea ID must be positive.");
        }

        String sql = "SELECT user_id, status FROM team_join_requests WHERE idea_id = ?";
        Map<Integer, TeamJoinRequest.Status> statuses = new HashMap<>();
        try (Connection connection = DatabaseConnection.connect();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setInt(1, ideaId);
            try (ResultSet rows = statement.executeQuery()) {
                while (rows.next()) {
                    statuses.put(rows.getInt("user_id"),
                            TeamJoinRequest.Status.valueOf(rows.getString("status")));
                }
            }
        }
        return statuses;
    }

    public List<TeamJoinRequest> findPendingByIdeaId(int ideaId) throws SQLException {
        if (ideaId <= 0) {
            throw new IllegalArgumentException("Idea ID must be positive.");
        }

        String sql = """
                SELECT r.idea_id, r.user_id, u.full_name, u.email, r.status, r.requested_at
                FROM team_join_requests r
                JOIN users u ON u.user_id = r.user_id
                WHERE r.idea_id = ? AND r.status = 'PENDING'
                ORDER BY r.requested_at, r.user_id
                """;
        List<TeamJoinRequest> requests = new ArrayList<>();
        try (Connection connection = DatabaseConnection.connect();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setInt(1, ideaId);
            try (ResultSet rows = statement.executeQuery()) {
                while (rows.next()) {
                    requests.add(new TeamJoinRequest(
                            rows.getInt("idea_id"),
                            rows.getInt("user_id"),
                            rows.getString("full_name"),
                            rows.getString("email"),
                            TeamJoinRequest.Status.valueOf(rows.getString("status")),
                            LocalDateTime.parse(rows.getString("requested_at").replace(' ', 'T'))
                    ));
                }
            }
        }
        return requests;
    }

    public boolean approve(int ideaId, int requesterId, int creatorId) throws SQLException {
        if (ideaId <= 0 || requesterId <= 0 || creatorId <= 0 || requesterId == creatorId) {
            return false;
        }

        String addMember = """
                INSERT INTO idea_members (idea_id, user_id, team_role)
                SELECT r.idea_id, r.user_id, 'CONTRIBUTOR'
                FROM team_join_requests r
                JOIN ideas i ON i.idea_id = r.idea_id
                JOIN users u ON u.user_id = r.user_id AND u.role = 'STUDENT'
                WHERE r.idea_id = ? AND r.user_id = ? AND r.status = 'PENDING'
                  AND i.submitted_by_user_id = ?
                """;
        String approveRequest = """
                UPDATE team_join_requests
                SET status = 'APPROVED', decided_at = CURRENT_TIMESTAMP
                WHERE idea_id = ? AND user_id = ? AND status = 'PENDING'
                  AND EXISTS (
                      SELECT 1 FROM ideas i
                      WHERE i.idea_id = team_join_requests.idea_id
                        AND i.submitted_by_user_id = ?
                  )
                """;
        try (Connection connection = DatabaseConnection.connect()) {
            connection.setAutoCommit(false);
            try (PreparedStatement add = connection.prepareStatement(addMember);
                 PreparedStatement approve = connection.prepareStatement(approveRequest)) {
                add.setInt(1, ideaId);
                add.setInt(2, requesterId);
                add.setInt(3, creatorId);
                if (add.executeUpdate() != 1) {
                    connection.rollback();
                    return false;
                }

                approve.setInt(1, ideaId);
                approve.setInt(2, requesterId);
                approve.setInt(3, creatorId);
                if (approve.executeUpdate() != 1) {
                    connection.rollback();
                    return false;
                }
                connection.commit();
                return true;
            } catch (SQLException e) {
                connection.rollback();
                throw e;
            }
        }
    }

    public boolean reject(int ideaId, int requesterId, int creatorId) throws SQLException {
        if (ideaId <= 0 || requesterId <= 0 || creatorId <= 0 || requesterId == creatorId) {
            return false;
        }

        String sql = """
                UPDATE team_join_requests
                SET status = 'REJECTED', decided_at = CURRENT_TIMESTAMP
                WHERE idea_id = ? AND user_id = ? AND status = 'PENDING'
                  AND EXISTS (
                      SELECT 1 FROM ideas i
                      WHERE i.idea_id = team_join_requests.idea_id
                        AND i.submitted_by_user_id = ?
                  )
                """;
        try (Connection connection = DatabaseConnection.connect();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setInt(1, ideaId);
            statement.setInt(2, requesterId);
            statement.setInt(3, creatorId);
            return statement.executeUpdate() == 1;
        }
    }
}
