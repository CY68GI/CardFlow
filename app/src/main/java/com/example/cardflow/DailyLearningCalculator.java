package com.example.cardflow;

import java.time.LocalDate;
import java.util.Objects;
import java.util.Set;

public final class DailyLearningCalculator {

    private DailyLearningCalculator() {
    }

    public static int computeStreak(Set<LocalDate> completedDates, LocalDate today) {
        Objects.requireNonNull(completedDates, "completedDates must not be null");
        Objects.requireNonNull(today, "today must not be null");

        LocalDate cursor;
        if (completedDates.contains(today)) {
            cursor = today;
        } else if (completedDates.contains(today.minusDays(1))) {
            cursor = today.minusDays(1);
        } else {
            return 0;
        }

        int streak = 0;
        while (completedDates.contains(cursor)) {
            streak++;
            cursor = cursor.minusDays(1);
        }
        return streak;
    }

    public static int estimatedDays(int remaining, int dailyGoal) {
        requirePositiveGoal(dailyGoal);
        if (remaining <= 0) {
            return 0;
        }
        return (int) (((long) remaining + dailyGoal - 1L) / dailyGoal);
    }

    public static int newRoundSize(int unseenCount, int dailyGoal) {
        requirePositiveGoal(dailyGoal);
        if (unseenCount <= 0) {
            return 0;
        }
        return Math.min(unseenCount, dailyGoal);
    }

    public static boolean isDayCompleted(int learnedCount, int dailyGoal, boolean bookFinished) {
        requirePositiveGoal(dailyGoal);
        if (learnedCount < 0) {
            throw new IllegalArgumentException("learnedCount must not be negative");
        }
        return bookFinished || learnedCount >= dailyGoal;
    }

    public static boolean shouldReconcileDailyCompletion(boolean alreadyCompleted,
                                                           int learnedCount, int dailyGoal,
                                                           boolean bookFinished) {
        requirePositiveGoal(dailyGoal);
        if (learnedCount < 0) {
            throw new IllegalArgumentException("learnedCount must not be negative");
        }
        if (alreadyCompleted || learnedCount == 0) {
            return false;
        }
        return isDayCompleted(learnedCount, dailyGoal, bookFinished);
    }

    private static void requirePositiveGoal(int dailyGoal) {
        if (dailyGoal <= 0) {
            throw new IllegalArgumentException("dailyGoal must be positive");
        }
    }
}