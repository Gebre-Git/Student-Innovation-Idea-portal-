package model;

import java.time.LocalDateTime;

public class TeamDiscussionMessage {
    private final int ideaId;
    private final int authorUserId;
    private final String authorName;
    private final Role authorRole;
    private final String message;
    private final LocalDateTime createdAt;

    public TeamDiscussionMessage(int ideaId, int authorUserId, String authorName,
                                 Role authorRole, String message, LocalDateTime createdAt) {
        this.ideaId = ideaId;
        this.authorUserId = authorUserId;
        this.authorName = authorName;
        this.authorRole = authorRole;
        this.message = message;
        this.createdAt = createdAt;
    }

    public int getIdeaId() { return ideaId; }
    public int getAuthorUserId() { return authorUserId; }
    public String getAuthorName() { return authorName; }
    public Role getAuthorRole() { return authorRole; }
    public String getMessage() { return message; }
    public LocalDateTime getCreatedAt() { return createdAt; }
}
