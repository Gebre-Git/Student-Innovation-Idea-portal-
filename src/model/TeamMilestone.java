package model;

import java.time.LocalDate;

public record TeamMilestone(
        int milestoneId,
        int ideaId,
        String title,
        String goal,
        LocalDate dueDate,
        String status) {
}
