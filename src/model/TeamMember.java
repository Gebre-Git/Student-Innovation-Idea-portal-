package model;

import java.time.LocalDateTime;

public class TeamMember {
    private final int ideaId;
    private final int userId;
    private final String teamRole;
    private final LocalDateTime joinedAt;

    public TeamMember(int ideaId, int userId, String teamRole) {
        this(ideaId, userId, teamRole, null);
    }

    public TeamMember(int ideaId, int userId, String teamRole, LocalDateTime joinedAt) {
        this.ideaId = ideaId;
        this.userId = userId;
        this.teamRole = teamRole;
        this.joinedAt = joinedAt;
    }

    public boolean hasRole() {
        return teamRole != null && !teamRole.isEmpty();
    }

    public int getIdeaId() { return ideaId; }
    public int getUserId() { return userId; }
    public String getTeamRole() { return teamRole; }
    public LocalDateTime getJoinedAt() { return joinedAt; }
}
