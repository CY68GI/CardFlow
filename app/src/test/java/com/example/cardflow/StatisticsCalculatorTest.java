package com.example.cardflow;

import org.junit.Test;

import java.time.LocalDate;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static org.junit.Assert.assertEquals;

public class StatisticsCalculatorTest {

    @Test
    public void completionPercentHandlesEmptyAndRoundedProgress() {
        assertEquals(0, StatisticsCalculator.completionPercent(0, 0));
        assertEquals(0, StatisticsCalculator.completionPercent(0, 4540));
        assertEquals(1, StatisticsCalculator.completionPercent(35, 4540));
        assertEquals(50, StatisticsCalculator.completionPercent(1, 2));
        assertEquals(100, StatisticsCalculator.completionPercent(4540, 4540));
    }

    @Test
    public void recentSevenDaysUsesOldestToTodayOrderAndFillsMissingDatesWithZero() {
        LocalDate today = LocalDate.of(2026, 12, 23);
        Map<LocalDate, Integer> learned = new HashMap<>();
        learned.put(LocalDate.of(2026, 12, 16), 9);
        learned.put(today, 4);
        learned.put(today.minusDays(2), 5);
        learned.put(today.minusDays(6), 1);

        List<DailyLearnedPoint> points = StatisticsCalculator.recentSevenDays(today, learned);

        assertEquals(7, points.size());
        assertEquals(LocalDate.of(2026, 12, 17), points.get(0).getDate());
        assertEquals(LocalDate.of(2026, 12, 23), points.get(6).getDate());
        assertEquals(Arrays.asList(1, 0, 0, 0, 5, 0, 4), counts(points));
    }

    @Test
    public void recentSevenDaysReturnsSevenZerosWhenNoRecordsExist() {
        LocalDate today = LocalDate.of(2026, 12, 23);

        List<DailyLearnedPoint> points = StatisticsCalculator.recentSevenDays(
                today, Collections.emptyMap());

        assertEquals(7, points.size());
        assertEquals(Arrays.asList(0, 0, 0, 0, 0, 0, 0), counts(points));
        assertEquals(LocalDate.of(2026, 12, 17), points.get(0).getDate());
        assertEquals(today, points.get(6).getDate());
    }

    @Test
    public void barScaleAndHeightUseSafeMaximumAndProportionalScaling() {
        List<DailyLearnedPoint> allZero = StatisticsCalculator.recentSevenDays(
                LocalDate.of(2026, 12, 23), Collections.emptyMap());
        assertEquals(1, StatisticsCalculator.barScaleMaximum(allZero));
        assertEquals(1, StatisticsCalculator.barScaleMaximum(Collections.emptyList()));

        List<DailyLearnedPoint> mixed = Arrays.asList(
                new DailyLearnedPoint(LocalDate.of(2026, 12, 17), 5),
                new DailyLearnedPoint(LocalDate.of(2026, 12, 18), 20),
                new DailyLearnedPoint(LocalDate.of(2026, 12, 19), 10));
        int scaleMaximum = StatisticsCalculator.barScaleMaximum(mixed);
        assertEquals(20, scaleMaximum);
        assertEquals(0, StatisticsCalculator.barHeight(0, scaleMaximum, 100));
        assertEquals(25, StatisticsCalculator.barHeight(5, scaleMaximum, 100));
        assertEquals(50, StatisticsCalculator.barHeight(10, scaleMaximum, 100));
        assertEquals(100, StatisticsCalculator.barHeight(20, scaleMaximum, 100));
    }

    private static List<Integer> counts(List<DailyLearnedPoint> points) {
        Integer[] counts = new Integer[points.size()];
        for (int index = 0; index < points.size(); index++) {
            counts[index] = points.get(index).getLearnedCount();
        }
        return Arrays.asList(counts);
    }
}
