package dao;

import database.DatabaseConnection;
import model.TeamActionItem;
import model.TeamMilestone;

import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.Statement;
import java.time.LocalDate;
import java.util.List;

public class TeamPlanDAOCheck {
    private static final Path DATABASE_FILE = Path.of("database", "team-plan-check.db");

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
                    VALUES (1, 'Team idea', 'Description', 1, 1, 2),
                           (2, 'Other idea', 'Description', 1, 1, 5)
                    """);
            statement.executeUpdate("""
                    INSERT INTO idea_members (idea_id, user_id, team_role)
                    VALUES (1, 1, 'LEAD'), (1, 3, 'CONTRIBUTOR')
                    """);
        }
    }

    public static void main(String[] args) throws Exception {
        Files.deleteIfExists(DATABASE_FILE);
        System.setProperty("portal.database.url", "jdbc:sqlite:" + DATABASE_FILE.toAbsolutePath());

        try {
            DatabaseConnection.initialize();
            seed();
            TeamPlanDAO plans = new TeamPlanDAO();
            LocalDate milestoneDue = LocalDate.of(2027, 2, 15);
            LocalDate actionDue = LocalDate.of(2027, 2, 10);

            check(!plans.createMilestone(1, 3, "Member milestone", "Not allowed", milestoneDue));
            check(!plans.createMilestone(1, 5, "Other helper milestone", "Not assigned", milestoneDue));
            check(!plans.createMilestone(1, 6, "Admin milestone", "Admins are read-only", milestoneDue));
            check(!plans.createMilestone(1, 1, " ", "No title", milestoneDue));
            check(plans.createMilestone(1, 1, "Prototype ready", "Build and test the first prototype",
                    milestoneDue));

            TeamMilestone milestone = plans.findMilestonesByIdeaId(1).get(0);
            check(milestone.title().equals("Prototype ready"));
            check(milestone.goal().equals("Build and test the first prototype"));
            check(milestone.dueDate().equals(milestoneDue));
            check(milestone.status().equals("PLANNED"));
            check(plans.findMilestonesByIdeaId(2).isEmpty());

            check(!plans.createActionItem(1, milestone.milestoneId(), 3, 3,
                    "Member creates item", "", actionDue));
            check(!plans.createActionItem(1, milestone.milestoneId(), 2, 4,
                    "Assign outsider", "", actionDue));
            check(!plans.createActionItem(1, milestone.milestoneId(), 2, 5,
                    "Assign other helper", "", actionDue));
            check(!plans.createActionItem(2, milestone.milestoneId(), 2, 3,
                    "Cross-idea item", "", actionDue));
            check(plans.createActionItem(1, milestone.milestoneId(), 2, 3,
                    "Test sensors", "Validate readings in both garden plots", actionDue));
            check(plans.createActionItem(1, milestone.milestoneId(), 1, 2,
                    "Review findings", "", actionDue));

            List<TeamActionItem> items = plans.findActionItemsByMilestoneId(milestone.milestoneId());
            check(items.size() == 2);
            TeamActionItem memberItem = items.get(0);
            check(memberItem.title().equals("Test sensors"));
            check(memberItem.details().equals("Validate readings in both garden plots"));
            check(memberItem.ownerUserId() == 3);
            check(memberItem.ownerName().equals("Team Member"));
            check(memberItem.dueDate().equals(actionDue));
            check(memberItem.status().equals("TODO"));
            TeamActionItem helperItem = items.get(1);
            check(helperItem.ownerUserId() == 2);
            check(plans.updateActionItemStatus(helperItem.actionItemId(), 2, "IN_PROGRESS"));
            check(!plans.updateActionItemStatus(helperItem.actionItemId(), 3, "DONE"));

            check(!plans.updateActionItemStatus(memberItem.actionItemId(), 4, "DONE"));
            check(!plans.updateActionItemStatus(memberItem.actionItemId(), 6, "DONE"));
            check(!plans.updateActionItemStatus(memberItem.actionItemId(), 5, "DONE"));
            check(!plans.updateActionItemStatus(memberItem.actionItemId(), 3, "PLANNED"));
            check(plans.updateActionItemStatus(memberItem.actionItemId(), 3, "IN_PROGRESS"));
            check(plans.updateActionItemStatus(memberItem.actionItemId(), 2, "DONE"));
            check(plans.updateActionItemStatus(memberItem.actionItemId(), 1, "TODO"));

            check(!plans.updateMilestoneStatus(1, milestone.milestoneId(), 3, "DONE"));
            check(!plans.updateMilestoneStatus(1, milestone.milestoneId(), 6, "DONE"));
            check(!plans.updateMilestoneStatus(2, milestone.milestoneId(), 1, "DONE"));
            check(!plans.updateMilestoneStatus(1, milestone.milestoneId(), 1, "TODO"));
            check(plans.updateMilestoneStatus(1, milestone.milestoneId(), 2, "IN_PROGRESS"));
            check(plans.updateMilestoneStatus(1, milestone.milestoneId(), 1, "DONE"));

            TeamPlanDAO reopened = new TeamPlanDAO();
            check(reopened.findMilestonesByIdeaId(1).get(0).status().equals("DONE"));
            check(reopened.findActionItemsByMilestoneId(milestone.milestoneId()).get(0)
                    .status().equals("TODO"));
            System.out.println("Team plan DAO checks passed");
        } finally {
            Files.deleteIfExists(DATABASE_FILE);
        }
    }
}
