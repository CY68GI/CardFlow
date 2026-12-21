package com.example.cardflow;

public final class HomeDashboardState {

    private final BookLearningSummary summary;
    private final TodayBookState today;
    private final int streakDays;
    private final int estimatedDays;
    private final boolean hasActiveRound;
    private final int activeRemaining;

    public HomeDashboardState(BookLearningSummary summary, TodayBookState today,
                              int streakDays, int estimatedDays) {
        this(summary, today, streakDays, estimatedDays, false, 0);
    }

    public HomeDashboardState(BookLearningSummary summary, TodayBookState today,
                              int streakDays, int estimatedDays,
                              boolean hasActiveRound, int activeRemaining) {
        if (summary == null || today == null || streakDays < 0 || estimatedDays < 0) {
            throw new IllegalArgumentException("Invalid dashboard state");
        }
        if (summary.getBookId() != today.getBookId()) {
            throw new IllegalArgumentException("Dashboard summary and today state must use one book");
        }
        if (activeRemaining < 0 || (!hasActiveRound && activeRemaining != 0)) {
            throw new IllegalArgumentException("Invalid active round state");
        }

        this.summary = summary;
        this.today = today;
        this.streakDays = streakDays;
        this.estimatedDays = estimatedDays;
        this.hasActiveRound = hasActiveRound;
        this.activeRemaining = activeRemaining;
    }

    public BookLearningSummary getSummary() {
        return summary;
    }

    public TodayBookState getToday() {
        return today;
    }

    public int getStreakDays() {
        return streakDays;
    }

    public int getEstimatedDays() {
        return estimatedDays;
    }

    public int getTotalWords() {
        return summary.getTotalCount();
    }

    public int getMasteredWords() {
        return summary.getMasteredCount();
    }

    public int getRemainingWords() {
        return summary.getRemainingCount();
    }

    public int getTodayLearned() {
        return today.getLearnedCount();
    }

    public int getDailyGoal() {
        return today.getDailyGoal();
    }

    public boolean isTodayCompleted() {
        return today.isCompleted();
    }

    public int getRemainingDays() {
        return estimatedDays;
    }

    public boolean isBookFinished() {
        return summary.isBookFinished();
    }

    public boolean hasActiveRound() {
        return hasActiveRound;
    }

    public boolean getHasActiveRound() {
        return hasActiveRound;
    }

    public int getActiveRemaining() {
        return activeRemaining;
    }

    public int getActivePendingCount() {
        return activeRemaining;
    }
}