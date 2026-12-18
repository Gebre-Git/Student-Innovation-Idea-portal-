package model;

import java.time.LocalDateTime;

public class StatusHistory {
    private final int historyId;
    private final int ideaId;
    private final IdeaStatus oldStatus;
    private final IdeaStatus newStatus;
    private final Integer adminId;
    private final LocalDateTime changedAt;

    public StatusHistory(int ideaId, IdeaStatus oldStatus, IdeaStatus newStatus, Integer adminId) {
        this(0, ideaId, oldStatus, newStatus, adminId, null);
    }

    public StatusHistory(
            int historyId,
            int ideaId,
            IdeaStatus oldStatus,
            IdeaStatus newStatus,
            Integer adminId,
            LocalDateTime changedAt) {
        this.historyId = historyId;
        this.ideaId = ideaId;
        this.oldStatus = oldStatus;
        this.newStatus = newStatus;
        this.adminId = adminId;
        this.changedAt = changedAt;
    }

    public boolean isValid() {
        return historyId >= 0
                && ideaId > 0
                && newStatus != null
                && (adminId == null || adminId > 0);
    }

    public int getHistoryId() { return historyId; }
    public int getIdeaId() { return ideaId; }
    public IdeaStatus getOldStatus() { return oldStatus; }
    public IdeaStatus getNewStatus() { return newStatus; }
    public Integer getAdminId() { return adminId; }
    public LocalDateTime getChangedAt() { return changedAt; }
}
