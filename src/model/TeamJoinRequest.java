package model;

import java.time.LocalDateTime;

public class TeamJoinRequest {
    public enum Status {
        PENDING,
        APPROVED,
        REJECTED
    }

    private final int ideaId;
    private final int userId;
    private final String fullName;
    private final String email;
    private final Status status;
    private final LocalDateTime requestedAt;

    public TeamJoinRequest(int ideaId, int userId, String fullName, String email,
                           Status status, LocalDateTime requestedAt) {
        this.ideaId = ideaId;
        this.userId = userId;
        this.fullName = fullName;
        this.email = email;
        this.status = status;
        this.requestedAt = requestedAt;
    }

    public int getIdeaId() { return ideaId; }
    public int getUserId() { return userId; }
    public String getFullName() { return fullName; }
    public String getEmail() { return email; }
    public Status getStatus() { return status; }
    public LocalDateTime getRequestedAt() { return requestedAt; }
}
