package com.example.cardflow;

public final class LearningRound {

    private final long id;
    private final long bookId;
    private final String status;
    private final int initialCount;
    private final int pendingCount;
    private final long createdAt;
    private final Long completedAt;

    public LearningRound(long id, long bookId, String status, int initialCount,
                         int pendingCount, long createdAt, Long completedAt) {
        if (id <= 0 || bookId <= 0) {
            throw new IllegalArgumentException("Round and book ids must be positive");
        }
        if (!CardFlowDatabaseHelper.STATUS_ACTIVE.equals(status)
                && !CardFlowDatabaseHelper.STATUS_COMPLETED.equals(status)) {
            throw new IllegalArgumentException("Unsupported round status: " + status);
        }
        if (initialCount <= 0 || pendingCount < 0 || pendingCount > initialCount) {
            throw new IllegalArgumentException("Invalid round counts");
        }
        this.id = id;
        this.bookId = bookId;
        this.status = status;
        this.initialCount = initialCount;
        this.pendingCount = pendingCount;
        this.createdAt = createdAt;
        this.completedAt = completedAt;
    }

    public long getId() {
        return id;
    }

    public long getBookId() {
        return bookId;
    }

    public String getStatus() {
        return status;
    }

    public boolean isActive() {
        return CardFlowDatabaseHelper.STATUS_ACTIVE.equals(status);
    }

    public boolean isCompleted() {
        return CardFlowDatabaseHelper.STATUS_COMPLETED.equals(status);
    }

    public int getInitialCount() {
        return initialCount;
    }

    public int getPendingCount() {
        return pendingCount;
    }

    public long getCreatedAt() {
        return createdAt;
    }

    public Long getCompletedAt() {
        return completedAt;
    }
}