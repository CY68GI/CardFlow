package com.example.cardflow;

import java.time.LocalDate;

public final class DailyBookStats {

    private final long bookId;
    private final LocalDate studyDate;
    private final int learnedCount;
    private final boolean completed;
    private final Integer goalAtCompletion;
    private final Long completedAt;

    public DailyBookStats(long bookId, LocalDate studyDate, int learnedCount,
                          boolean completed, Integer goalAtCompletion, Long completedAt) {
        if (bookId <= 0 || studyDate == null || learnedCount < 0) {
            throw new IllegalArgumentException("Invalid daily book stats");
        }
        this.bookId = bookId;
        this.studyDate = studyDate;
        this.learnedCount = learnedCount;
        this.completed = completed;
        this.goalAtCompletion = goalAtCompletion;
        this.completedAt = completedAt;
    }

    public long getBookId() {
        return bookId;
    }

    public LocalDate getStudyDate() {
        return studyDate;
    }

    public int getLearnedCount() {
        return learnedCount;
    }

    public boolean isCompleted() {
        return completed;
    }

    public Integer getGoalAtCompletion() {
        return goalAtCompletion;
    }

    public Long getCompletedAt() {
        return completedAt;
    }
}