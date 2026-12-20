package com.example.cardflow;

public final class HomeDashboardState {

    private final BookLearningSummary summary;
    private final TodayBookState today;
    private final int streakDays;
    private final int estimatedDays;

    public HomeDashboardState(BookLearningSummary summary, TodayBookState today,
                              int streakDays, int estimatedDays) {
        if (summary == null || today == null || streakDays < 0 || estimatedDays < 0) {
            throw new IllegalArgumentException("Invalid dashboard state");
        }
        this.summary = summary;
        this.today = today;
        this.streakDays = streakDays;
        this.estimatedDays = estimatedDays;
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
}