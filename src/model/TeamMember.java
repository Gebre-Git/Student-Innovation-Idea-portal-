package model;

public class TeamMember {
    private int ideaId;
    private int userId;
    private String teamRole;

    public TeamMember(int ideaId, int userId, String teamRole) {
        this.ideaId = ideaId;
        this.userId = userId;
        this.teamRole = teamRole;
    }

    public boolean hasRole() {
        return teamRole != null && !teamRole.isEmpty();
    }

    public int getIdeaId() { return ideaId; }
    public int getUserId() { return userId; }
    public String getTeamRole() { return teamRole; }
}