package dao;

import database.DatabaseConnection;
import model.TeamJoinRequest;

import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.Statement;

public class TeamManagementDAOCheck {
    private static void check(boolean condition) {
        if (!condition) {
            throw new AssertionError();
        }
    }

    private static void seed() throws Exception {
        try (Connection connection = DatabaseConnection.connect();
             Statement statement = connection.createStatement()) {
            statement.executeUpdate("""
                    INSERT INTO users (user_id, full_name, email, password_hash, role)
                    VALUES (1, 'Creator', 'creator@example.test', 'hash', 'STUDENT'),
                           (2, 'Assigned Helper', 'helper@example.test', 'hash', 'HELPER'),
                           (3, 'Existing Member', 'member@example.test', 'hash', 'STUDENT'),
                           (4, 'Invited Student', 'invitee@example.test', 'hash', 'STUDENT'),
                           (5, 'Other Helper', 'other-helper@example.test', 'hash', 'HELPER')
                    """);
            statement.executeUpdate("""
                    INSERT INTO ideas (idea_id, title, description, category_id,
                                       submitted_by_user_id, helper_id)
                    VALUES (1, 'Team idea', 'Description', 1, 1, 2)
                    """);
            statement.executeUpdate("""
                    INSERT INTO idea_members (idea_id, user_id, team_role)
                    VALUES (1, 1, 'LEAD'), (1, 3, 'CONTRIBUTOR')
                    """);
            statement.executeUpdate("""
                    INSERT INTO team_join_requests (idea_id, user_id, status)
                    VALUES (1, 4, 'PENDING')
                    """);
        }
    }

    public static void main(String[] args) throws Exception {
        Path databaseFile = Files.createTempFile("team-management-check-", ".db");
        Files.deleteIfExists(databaseFile);
        System.setProperty("portal.database.url", "jdbc:sqlite:" + databaseFile);

        try {
            DatabaseConnection.initialize();
            seed();
            IdeaMemberDAO members = new IdeaMemberDAO();

            check(members.addMemberByAssignedHelper(1, 4, 2));
            check(!members.addMemberByAssignedHelper(1, 4, 5));
            check(!members.addMemberByAssignedHelper(1, 5, 2));
            check(!members.addMemberByAssignedHelper(1, 1, 2));
            check(!members.addMemberByAssignedHelper(1, 3, 2));
            check(members.findByIdeaId(1).stream().anyMatch(member -> member.getUserId() == 4));
            check(new TeamJoinRequestDAO().findStatus(1, 4)
                    .orElseThrow() == TeamJoinRequest.Status.APPROVED);

            check(!members.removeMemberByAssignedHelper(1, 3, 5));
            check(!members.removeMemberByAssignedHelper(1, 1, 2));
            check(members.removeMemberByAssignedHelper(1, 3, 2));
            check(members.findByIdeaId(1).stream().noneMatch(member -> member.getUserId() == 3));

            check(members.removeMemberByAssignedHelper(1, 4, 2));
            check(members.findByIdeaId(1).stream().noneMatch(member -> member.getUserId() == 4));

            System.out.println("Team management DAO checks passed");
        } finally {
            Files.deleteIfExists(databaseFile);
        }
    }
}
