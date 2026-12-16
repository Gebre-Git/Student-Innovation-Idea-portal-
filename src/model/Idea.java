package model;

import java.time.LocalDateTime;
import java.util.Set;

public class Idea {
    public static final String STATUS_SUBMITTED = "SUBMITTED";
    public static final String STATUS_UNDER_REVIEW = "UNDER_REVIEW";
    public static final String STATUS_APPROVED = "APPROVED";
    public static final String STATUS_REJECTED = "REJECTED";

    private static final Set<String> VALID_STATUSES = Set.of(
            STATUS_SUBMITTED, STATUS_UNDER_REVIEW, STATUS_APPROVED, STATUS_REJECTED);

    private final int ideaId;
    private final String title;
    private final String description;
    private final int categoryId;
    private final int submittedByUserId;
    private final Integer helperId;
    private final Integer reviewedByAdminId;
    private final String status;
    private final LocalDateTime createdAt;
    private final LocalDateTime updatedAt;

    public Idea(String title, String description, int categoryId, int submittedByUserId) {
        this(0, title, description, categoryId, submittedByUserId,
                null, null, STATUS_SUBMITTED, null, null);
    }

    public Idea(int ideaId, String title, String description, int categoryId,
                int submittedByUserId, Integer helperId, Integer reviewedByAdminId,
                String status, LocalDateTime createdAt, LocalDateTime updatedAt) {
        this.ideaId = ideaId;
        this.title = title;
        this.description = description;
        this.categoryId = categoryId;
        this.submittedByUserId = submittedByUserId;
        this.helperId = helperId;
        this.reviewedByAdminId = reviewedByAdminId;
        this.status = status;
        this.createdAt = createdAt;
        this.updatedAt = updatedAt;
    }

    public boolean isValid() {
        return ideaId >= 0
                && title != null && !title.trim().isEmpty() && title.length() <= 200
                && description != null && !description.trim().isEmpty()
                && categoryId > 0
                && submittedByUserId > 0
                && (helperId == null || helperId > 0)
                && (reviewedByAdminId == null || reviewedByAdminId > 0)
                && VALID_STATUSES.contains(status);
    }

    public int getIdeaId() { return ideaId; }
    public String getTitle() { return title; }
    public String getDescription() { return description; }
    public int getCategoryId() { return categoryId; }
    public int getSubmittedByUserId() { return submittedByUserId; }
    public Integer getHelperId() { return helperId; }
    public Integer getReviewedByAdminId() { return reviewedByAdminId; }
    public String getStatus() { return status; }
    public LocalDateTime getCreatedAt() { return createdAt; }
    public LocalDateTime getUpdatedAt() { return updatedAt; }
}
