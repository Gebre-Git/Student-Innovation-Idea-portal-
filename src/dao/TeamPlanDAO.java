package dao;

import database.DatabaseConnection;
import model.TeamActionItem;
import model.TeamMilestone;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;

public class TeamPlanDAO {
    private static final Set<String> MILESTONE_STATUSES = Set.of("PLANNED", "IN_PROGRESS", "DONE");
    private static final Set<String> ACTION_STATUSES = Set.of("TODO", "IN_PROGRESS", "DONE");

    public boolean createMilestone(int ideaId, int actorUserId, String title, String goal,
                                   LocalDate dueDate) throws SQLException {
        if (ideaId <= 0 || actorUserId <= 0 || !validText(title, 200)
                || !validText(goal, 4000) || dueDate == null) {
            return false;
        }

        String sql = """
                INSERT INTO team_milestones (idea_id, title, goal, due_date)
                SELECT i.idea_id, ?, ?, ?
                FROM ideas i
                JOIN users actor ON actor.user_id = ?
                WHERE i.idea_id = ?
                  AND (
                      (i.submitted_by_user_id = actor.user_id AND actor.role = 'STUDENT')
                      OR (i.helper_id = actor.user_id AND actor.role = 'HELPER')
                  )
                """;
        try (Connection connection = DatabaseConnection.connect();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, title.strip());
            statement.setString(2, goal.strip());
            statement.setString(3, dueDate.toString());
            statement.setInt(4, actorUserId);
            statement.setInt(5, ideaId);
            return statement.executeUpdate() == 1;
        }
    }

    public List<TeamMilestone> findMilestonesByIdeaId(int ideaId) throws SQLException {
        if (ideaId <= 0) {
            throw new IllegalArgumentException("Idea ID must be positive.");
        }

        // Put upcoming deadlines first; milestone_id stabilizes ties.
        String sql = """
                SELECT milestone_id, idea_id, title, goal, due_date, status
                FROM team_milestones
                WHERE idea_id = ?
                ORDER BY due_date, milestone_id
                """;
        List<TeamMilestone> milestones = new ArrayList<>();
        try (Connection connection = DatabaseConnection.connect();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setInt(1, ideaId);
            try (ResultSet rows = statement.executeQuery()) {
                while (rows.next()) {
                    milestones.add(new TeamMilestone(
                            rows.getInt("milestone_id"),
                            rows.getInt("idea_id"),
                            rows.getString("title"),
                            rows.getString("goal"),
                            parseDate(rows.getString("due_date")),
                            rows.getString("status")
                    ));
                }
            }
        }
        return milestones;
    }

    public boolean updateMilestoneStatus(int ideaId, int milestoneId, int actorUserId,
                                         String status) throws SQLException {
        if (ideaId <= 0 || milestoneId <= 0 || actorUserId <= 0
                || status == null || !MILESTONE_STATUSES.contains(status)) {
            return false;
        }

        String sql = """
                UPDATE team_milestones
                SET status = ?
                WHERE milestone_id = ? AND idea_id = ?
                  AND EXISTS (
                      SELECT 1
                      FROM ideas i
                      JOIN users actor ON actor.user_id = ?
                      WHERE i.idea_id = team_milestones.idea_id
                        AND (
                            (i.submitted_by_user_id = actor.user_id AND actor.role = 'STUDENT')
                            OR (i.helper_id = actor.user_id AND actor.role = 'HELPER')
                        )
                  )
                """;
        try (Connection connection = DatabaseConnection.connect();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, status);
            statement.setInt(2, milestoneId);
            statement.setInt(3, ideaId);
            statement.setInt(4, actorUserId);
            return statement.executeUpdate() == 1;
        }
    }

    public boolean createActionItem(int ideaId, int milestoneId, int actorUserId,
                                    int ownerUserId, String title, String details,
                                    LocalDate dueDate) throws SQLException {
        if (ideaId <= 0 || milestoneId <= 0 || actorUserId <= 0 || ownerUserId <= 0
                || !validText(title, 200) || details == null || details.length() > 4000
                || dueDate == null) {
            return false;
        }

        String sql = """
                INSERT INTO team_action_items
                    (milestone_id, title, details, owner_user_id, due_date)
                SELECT m.milestone_id, ?, ?, owner.user_id, ?
                FROM team_milestones m
                JOIN ideas i ON i.idea_id = m.idea_id
                JOIN users actor ON actor.user_id = ?
                JOIN users owner ON owner.user_id = ?
                WHERE m.milestone_id = ? AND i.idea_id = ?
                  AND (
                      (i.submitted_by_user_id = actor.user_id AND actor.role = 'STUDENT')
                      OR (i.helper_id = actor.user_id AND actor.role = 'HELPER')
                  )
                  AND (
                      (i.submitted_by_user_id = owner.user_id AND owner.role = 'STUDENT')
                      OR (i.helper_id = owner.user_id AND owner.role = 'HELPER')
                      OR EXISTS (
                          SELECT 1 FROM idea_members member
                          WHERE member.idea_id = i.idea_id
                            AND member.user_id = owner.user_id AND owner.role = 'STUDENT'
                      )
                  )
                """;
        try (Connection connection = DatabaseConnection.connect();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, title.strip());
            statement.setString(2, details.strip());
            statement.setString(3, dueDate.toString());
            statement.setInt(4, actorUserId);
            statement.setInt(5, ownerUserId);
            statement.setInt(6, milestoneId);
            statement.setInt(7, ideaId);
            return statement.executeUpdate() == 1;
        }
    }

    public List<TeamActionItem> findActionItemsByMilestoneId(int milestoneId) throws SQLException {
        if (milestoneId <= 0) {
            throw new IllegalArgumentException("Milestone ID must be positive.");
        }

        // Order work by due date so the most urgent items are easiest to find.
        String sql = """
                SELECT a.action_item_id, a.milestone_id, a.title, a.details,
                       a.owner_user_id, u.full_name, a.due_date, a.status
                FROM team_action_items a
                JOIN users u ON u.user_id = a.owner_user_id
                WHERE a.milestone_id = ?
                ORDER BY a.due_date, a.action_item_id
                """;
        List<TeamActionItem> items = new ArrayList<>();
        try (Connection connection = DatabaseConnection.connect();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setInt(1, milestoneId);
            try (ResultSet rows = statement.executeQuery()) {
                while (rows.next()) {
                    items.add(new TeamActionItem(
                            rows.getInt("action_item_id"),
                            rows.getInt("milestone_id"),
                            rows.getString("title"),
                            rows.getString("details"),
                            rows.getInt("owner_user_id"),
                            rows.getString("full_name"),
                            parseDate(rows.getString("due_date")),
                            rows.getString("status")
                    ));
                }
            }
        }
        return items;
    }

    public boolean updateActionItemStatus(int actionItemId, int actorUserId, String status)
            throws SQLException {
        if (actionItemId <= 0 || actorUserId <= 0
                || status == null || !ACTION_STATUSES.contains(status)) {
            return false;
        }

        String sql = """
                UPDATE team_action_items
                SET status = ?
                WHERE action_item_id = ?
                  AND EXISTS (
                      SELECT 1
                      FROM team_milestones m
                      JOIN ideas i ON i.idea_id = m.idea_id
                      JOIN users actor ON actor.user_id = ?
                      WHERE m.milestone_id = team_action_items.milestone_id
                        AND (
                            team_action_items.owner_user_id = actor.user_id
                            OR (i.submitted_by_user_id = actor.user_id AND actor.role = 'STUDENT')
                            OR (i.helper_id = actor.user_id AND actor.role = 'HELPER')
                        )
                  )
                """;
        try (Connection connection = DatabaseConnection.connect();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, status);
            statement.setInt(2, actionItemId);
            statement.setInt(3, actorUserId);
            return statement.executeUpdate() == 1;
        }
    }

    private static boolean validText(String value, int maxLength) {
        return value != null && !value.isBlank() && value.strip().length() <= maxLength;
    }

    private static LocalDate parseDate(String value) throws SQLException {
        try {
            return LocalDate.parse(value);
        } catch (DateTimeParseException e) {
            throw new SQLException("Invalid date stored in the team plan.", e);
        }
    }
}
