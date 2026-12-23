package com.example.cardflow;

import java.time.LocalDate;

public final class DailyLearnedPoint {

    private final LocalDate date;
    private final int learnedCount;

    public DailyLearnedPoint(LocalDate date, int learnedCount) {
        if (date == null || learnedCount < 0) {
            throw new IllegalArgumentException("Invalid daily learned point");
        }
        this.date = date;
        this.learnedCount = learnedCount;
    }

    public LocalDate getDate() {
        return date;
    }

    public int getLearnedCount() {
        return learnedCount;
    }
}
