package model;

import java.time.LocalDate;

public record TeamActionItem(
        int actionItemId,
        int milestoneId,
        String title,
        String details,
        int ownerUserId,
        String ownerName,
        LocalDate dueDate,
        String status) {
}
