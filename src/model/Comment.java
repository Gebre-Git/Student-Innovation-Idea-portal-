package model;
import java.time.LocalDateTime;

public class Comment {
    private int commentId;
    private int ideaId;
    private int adminId;
    private String commentText;
    private LocalDateTime createdAt;

    public Comment(int commentId, int ideaId, int adminId, String commentText) {
        this.commentId = commentId;
        this.ideaId = ideaId;
        this.adminId = adminId;
        this.commentText = commentText;
        this.createdAt = LocalDateTime.now();
    }

    public boolean isValid() {
        return commentText != null && !commentText.trim().isEmpty();
    }

    public String getCommentText() { return commentText; }
    public int getIdeaId() { return ideaId; }
    public int getAdminId() { return adminId; }
    public LocalDateTime getCreatedAt() { return createdAt; }
}
