package model;

import java.time.LocalDateTime;

public class Comment {
    private final int commentId;
    private final int ideaId;
    private final int adminId;
    private final String commentText;
    private final LocalDateTime createdAt;

    public Comment(int ideaId, int adminId, String commentText) {
        this(0, ideaId, adminId, commentText, null);
    }

    public Comment(int commentId, int ideaId, int adminId, String commentText) {
        this(commentId, ideaId, adminId, commentText, LocalDateTime.now());
    }

    public Comment(int commentId, int ideaId, int adminId, String commentText, LocalDateTime createdAt) {
        this.commentId = commentId;
        this.ideaId = ideaId;
        this.adminId = adminId;
        this.commentText = commentText;
        this.createdAt = createdAt;
    }

    public boolean isValid() {
        return commentText != null && !commentText.trim().isEmpty();
    }

    public int getCommentId() { return commentId; }
    public String getCommentText() { return commentText; }
    public int getIdeaId() { return ideaId; }
    public int getAdminId() { return adminId; }
    public LocalDateTime getCreatedAt() { return createdAt; }
}
