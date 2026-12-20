package com.example.cardflow;

import java.time.LocalDate;

public final class TodayBookState {

    private final long bookId;
    private final LocalDate studyDate;
    private final int learnedCount;
    private final int dailyGoal;
    private final boolean completed;
    private final boolean bookFinished;

    public TodayBookState(long bookId, LocalDate studyDate, int learnedCount,
                          int dailyGoal, boolean completed, boolean bookFinished) {
        if (bookId <= 0 || studyDate == null || learnedCount < 0 || dailyGoal <= 0) {
            throw new IllegalArgumentException("Invalid today book state");
        }
        this.bookId = bookId;
        this.studyDate = studyDate;
        this.learnedCount = learnedCount;
        this.dailyGoal = dailyGoal;
        this.completed = completed;
        this.bookFinished = bookFinished;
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

    public int getDailyGoal() {
        return dailyGoal;
    }

    public boolean isCompleted() {
        return completed;
    }

    public boolean isBookFinished() {
        return bookFinished;
    }
}