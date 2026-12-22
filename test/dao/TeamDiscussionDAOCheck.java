package dao;

import database.DatabaseConnection;
import model.Role;

import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.Statement;

public class TeamDiscussionDAOCheck {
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
                    VALUES (1, 'Idea Creator', 'creator@example.test', 'hash', 'STUDENT'),
                           (2, 'Assigned Helper', 'helper@example.test', 'hash', 'HELPER'),
                           (3, 'Team Member', 'member@example.test', 'hash', 'STUDENT'),
                           (4, 'Outside Student', 'outside@example.test', 'hash', 'STUDENT'),
                           (5, 'Other Helper', 'other-helper@example.test', 'hash', 'HELPER'),
                           (6, 'Admin', 'admin@example.test', 'hash', 'ADMIN')
                    """);
            statement.executeUpdate("""
                    INSERT INTO ideas (idea_id, title, description, category_id,
                                       submitted_by_user_id, helper_id)
                    VALUES (1, 'Assigned idea', 'Description', 1, 1, 2),
                           (2, 'Other idea', 'Description', 1, 1, 5)
                    """);
            statement.executeUpdate("""
                    INSERT INTO idea_members (idea_id, user_id, team_role)
                    VALUES (1, 1, 'LEAD'), (1, 3, 'CONTRIBUTOR')
                    """);
        }
    }

    public static void main(String[] args) throws Exception {
        Path databaseFile = Files.createTempFile("team-discussion-check-", ".db");
        Files.deleteIfExists(databaseFile);
        System.setProperty("portal.database.url", "jdbc:sqlite:" + databaseFile);

        try {
            DatabaseConnection.initialize();
            seed();
            TeamDiscussionDAO discussion = new TeamDiscussionDAO();

            check(discussion.postMessage(1, 1, "  We will meet Friday.  "));
            check(discussion.postMessage(1, 2, "I can help review the prototype."));
            check(discussion.postMessage(1, 3, "I will prepare the materials."));
            check(!discussion.postMessage(1, 4, "Can I join?"));
            check(!discussion.postMessage(1, 5, "Not assigned to this idea."));
            check(!discussion.postMessage(2, 2, "Not assigned to this idea."));
            check(!discussion.postMessage(1, 6, "Admin review belongs in feedback."));
            check(!discussion.postMessage(1, 3, "   "));
            check(!discussion.postMessage(1, 3, "x".repeat(4001)));

            var messages = discussion.findByIdeaId(1);
            check(messages.size() == 3);
            check(messages.get(0).getMessage().equals("We will meet Friday."));
            check(messages.get(0).getAuthorRole() == Role.STUDENT);
            check(messages.get(1).getAuthorRole() == Role.HELPER);
            check(messages.get(1).getAuthorName().equals("Assigned Helper"));
            check(messages.get(2).getAuthorName().equals("Team Member"));

            System.out.println("Team discussion DAO checks passed");
        } finally {
            Files.deleteIfExists(databaseFile);
        }
    }
}
