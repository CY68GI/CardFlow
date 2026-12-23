package com.example.cardflow;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Objects;

public final class StatisticsCalculator {

    private StatisticsCalculator() {
    }

    public static int completionPercent(int mastered, int total) {
        if (mastered < 0 || total < 0 || mastered > total) {
            throw new IllegalArgumentException("Invalid mastery counts");
        }
        if (total == 0) {
            return 0;
        }
        return (int) Math.round(mastered * 100.0 / total);
    }

    public static List<DailyLearnedPoint> recentSevenDays(
            LocalDate today, Map<LocalDate, Integer> learnedByDate) {
        Objects.requireNonNull(today, "today must not be null");
        List<DailyLearnedPoint> points = new ArrayList<>(7);
        for (int daysAgo = 6; daysAgo >= 0; daysAgo--) {
            LocalDate date = today.minusDays(daysAgo);
            Integer count = learnedByDate == null ? null : learnedByDate.get(date);
            int learnedCount = count == null ? 0 : count;
            if (learnedCount < 0) {
                throw new IllegalArgumentException("learnedCount must not be negative");
            }
            points.add(new DailyLearnedPoint(date, learnedCount));
        }
        return Collections.unmodifiableList(points);
    }

    public static int barScaleMaximum(List<DailyLearnedPoint> points) {
        int maximum = 0;
        if (points != null) {
            for (DailyLearnedPoint point : points) {
                if (point == null) {
                    throw new IllegalArgumentException("Points must not contain null");
                }
                maximum = Math.max(maximum, point.getLearnedCount());
            }
        }
        return Math.max(1, maximum);
    }

    public static int barHeight(int value, int scaleMaximum, int maxBarHeight) {
        if (value < 0 || scaleMaximum < 1 || maxBarHeight < 0) {
            throw new IllegalArgumentException("Invalid bar height inputs");
        }
        long scaled = (long) value * maxBarHeight / scaleMaximum;
        return (int) Math.min(maxBarHeight, scaled);
    }
}
