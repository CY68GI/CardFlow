package com.example.cardflow;

public final class BookProgress {

    private final long bookId;
    private final int totalCount;
    private final int knownCount;
    private final int weakCount;
    private final int unseenCount;
    private final boolean hasActiveSession;
    private final int activeCurrentIndex;
    private final int activeTotalCount;

    public BookProgress(long bookId, int totalCount, int knownCount, int weakCount,
                        int unseenCount, boolean hasActiveSession,
                        int activeCurrentIndex, int activeTotalCount) {
        this.bookId = bookId;
        this.totalCount = totalCount;
        this.knownCount = knownCount;
        this.weakCount = weakCount;
        this.unseenCount = unseenCount;
        this.hasActiveSession = hasActiveSession;
        this.activeCurrentIndex = activeCurrentIndex;
        this.activeTotalCount = activeTotalCount;
    }

    public long getBookId() {
        return bookId;
    }

    public int getTotalCount() {
        return totalCount;
    }

    public int getKnownCount() {
        return knownCount;
    }

    public int getWeakCount() {
        return weakCount;
    }

    public int getUnseenCount() {
        return unseenCount;
    }

    public boolean hasActiveSession() {
        return hasActiveSession;
    }

    public int getActiveCurrentNumber() {
        return hasActiveSession ? activeCurrentIndex + 1 : 0;
    }

    public int getActiveTotalCount() {
        return activeTotalCount;
    }
}