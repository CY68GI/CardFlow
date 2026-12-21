package com.example.cardflow;

import org.junit.Test;

import java.time.LocalDate;
import java.util.Arrays;
import java.util.HashSet;
import java.util.Set;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

public class DailyLearningCalculatorTest {

    private static final LocalDate TODAY = LocalDate.of(2026, 12, 21);

    @Test
    public void streakCountsTodayAndConsecutivePreviousDays() {
        Set<LocalDate> dates = dates(TODAY, TODAY.minusDays(1), TODAY.minusDays(2));

        assertEquals(3, DailyLearningCalculator.computeStreak(dates, TODAY));
    }

    @Test
    public void streakStartsAtYesterdayWhenTodayIsNotCompleted() {
        Set<LocalDate> dates = dates(TODAY.minusDays(1), TODAY.minusDays(2), TODAY.minusDays(3));

        assertEquals(3, DailyLearningCalculator.computeStreak(dates, TODAY));
    }

    @Test
    public void missingDayResetsStreak() {
        Set<LocalDate> dates = dates(TODAY, TODAY.minusDays(1), TODAY.minusDays(3),
                TODAY.minusDays(4), TODAY.minusDays(5));

        assertEquals(2, DailyLearningCalculator.computeStreak(dates, TODAY));
        assertEquals(0, DailyLearningCalculator.computeStreak(
                dates(TODAY.minusDays(2), TODAY.minusDays(3)), TODAY));
    }

    @Test
    public void streakRestartsAtOneWhenTodayCompletesAfterAMissedDay() {
        Set<LocalDate> dates = dates(TODAY, TODAY.minusDays(2), TODAY.minusDays(3));

        assertEquals(1, DailyLearningCalculator.computeStreak(dates, TODAY));
    }

    @Test
    public void sameDateFromMultipleBooksCountsAsOneDay() {
        Set<LocalDate> dates = new HashSet<>();
        dates.add(TODAY);
        dates.add(TODAY);
        dates.add(TODAY.minusDays(1));
        dates.add(TODAY.minusDays(1));

        assertEquals(2, dates.size());
        assertEquals(2, DailyLearningCalculator.computeStreak(dates, TODAY));
    }

    @Test
    public void estimatedDaysRoundsUpAndHandlesFewerRemainingThanGoal() {
        assertEquals(0, DailyLearningCalculator.estimatedDays(0, 10));
        assertEquals(0, DailyLearningCalculator.estimatedDays(-3, 10));
        assertEquals(1, DailyLearningCalculator.estimatedDays(3, 10));
        assertEquals(1, DailyLearningCalculator.estimatedDays(10, 10));
        assertEquals(2, DailyLearningCalculator.estimatedDays(11, 10));
        assertEquals(3, DailyLearningCalculator.estimatedDays(21, 10));
    }

    @Test
    public void newRoundSizeUsesAtMostTheDailyGoal() {
        assertEquals(0, DailyLearningCalculator.newRoundSize(0, 10));
        assertEquals(3, DailyLearningCalculator.newRoundSize(3, 10));
        assertEquals(10, DailyLearningCalculator.newRoundSize(10, 10));
        assertEquals(10, DailyLearningCalculator.newRoundSize(15, 10));
    }

    @Test
    public void dayIsCompletedByGoalOrFinishedBook() {
        assertFalse(DailyLearningCalculator.isDayCompleted(0, 10, false));
        assertFalse(DailyLearningCalculator.isDayCompleted(9, 10, false));
        assertTrue(DailyLearningCalculator.isDayCompleted(10, 10, false));
        assertTrue(DailyLearningCalculator.isDayCompleted(20, 10, false));
        assertTrue(DailyLearningCalculator.isDayCompleted(3, 10, true));
    }

    @Test
    public void goalReconciliationNeverRevokesCompletedDay() {
        assertFalse(DailyLearningCalculator.shouldReconcileDailyCompletion(
                true, 8, 100, false));
    }

    @Test
    public void loweringGoalCompletesDayWhenAlreadyEnoughLearned() {
        assertTrue(DailyLearningCalculator.shouldReconcileDailyCompletion(
                false, 8, 5, false));
        assertTrue(DailyLearningCalculator.shouldReconcileDailyCompletion(
                false, 4, 4, false));
    }

    @Test
    public void raisingGoalKeepsDayIncompleteUntilNewTargetIsReached() {
        assertFalse(DailyLearningCalculator.shouldReconcileDailyCompletion(
                false, 8, 20, false));
        assertTrue(DailyLearningCalculator.shouldReconcileDailyCompletion(
                false, 20, 20, false));
    }

    @Test
    public void zeroLearnedDoesNotCompleteDayEvenForFinishedBook() {
        assertFalse(DailyLearningCalculator.shouldReconcileDailyCompletion(
                false, 0, 10, true));
    }

    @Test(expected = IllegalArgumentException.class)
    public void nonPositiveGoalIsRejected() {
        DailyLearningCalculator.estimatedDays(5, 0);
    }

    private static Set<LocalDate> dates(LocalDate... values) {
        return new HashSet<>(Arrays.asList(values));
    }
}