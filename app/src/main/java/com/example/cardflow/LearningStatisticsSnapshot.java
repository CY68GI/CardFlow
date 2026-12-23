package com.example.cardflow;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public final class LearningStatisticsSnapshot {

    private final BookLearningSummary summary;
    private final TodayBookState todayState;
    private final int streakDays;
    private final long totalWrongCount;
    private final int completedDays;
    private final List<DailyLearnedPoint> recentDays;

    public LearningStatisticsSnapshot(BookLearningSummary summary,
                                      TodayBookState todayState,
                                      int streakDays,
                                      long totalWrongCount,
                                      int completedDays,
                                      List<DailyLearnedPoint> recentDays) {
        if (summary == null || todayState == null || recentDays == null
                || summary.getBookId() != todayState.getBookId()
                || streakDays < 0 || totalWrongCount < 0 || completedDays < 0
                || recentDays.size() != 7) {
            throw new IllegalArgumentException("Invalid learning statistics snapshot");
        }
        for (DailyLearnedPoint point : recentDays) {
            if (point == null) {
                throw new IllegalArgumentException("Recent days must not contain null");
            }
        }
        this.summary = summary;
        this.todayState = todayState;
        this.streakDays = streakDays;
        this.totalWrongCount = totalWrongCount;
        this.completedDays = completedDays;
        this.recentDays = Collections.unmodifiableList(new ArrayList<>(recentDays));
    }

    public long getBookId() {
        return summary.getBookId();
    }

    public BookLearningSummary getSummary() {
        return summary;
    }

    public TodayBookState getTodayState() {
        return todayState;
    }

    public int getStreakDays() {
        return streakDays;
    }

    public long getTotalWrongCount() {
        return totalWrongCount;
    }

    public int getCompletedDays() {
        return completedDays;
    }

    public List<DailyLearnedPoint> getRecentDays() {
        return recentDays;
    }
}
