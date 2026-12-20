package com.example.cardflow;

import org.junit.Test;

import java.util.Arrays;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

public class AppPreferencesTest {

    @Test
    public void dailyGoalOptionsMatchTheFixedListInOrder() {
        assertEquals(
                Arrays.asList(5, 10, 20, 30, 40, 50, 60, 70, 80, 90, 100),
                DailyGoalOptions.values());
    }

    @Test
    public void onlyFixedListValuesAreValidDailyGoals() {
        for (int value : DailyGoalOptions.values()) {
            assertTrue("Expected valid goal: " + value, DailyGoalOptions.isValid(value));
        }
        assertFalse(DailyGoalOptions.isValid(-1));
        assertFalse(DailyGoalOptions.isValid(0));
        assertFalse(DailyGoalOptions.isValid(15));
        assertFalse(DailyGoalOptions.isValid(25));
        assertFalse(DailyGoalOptions.isValid(101));
    }

    @Test
    public void invalidOrMissingBookCodeFallsBackToCet4() {
        assertEquals("cet4", AppPreferences.resolveBookCode(null));
        assertEquals("cet4", AppPreferences.resolveBookCode(""));
        assertEquals("cet4", AppPreferences.resolveBookCode("unknown"));
        assertEquals("cet4", AppPreferences.resolveBookCode("cet4"));
        assertEquals("cet6", AppPreferences.resolveBookCode("cet6"));
    }

    @Test
    public void invalidOrMissingDailyGoalFallsBackToTen() {
        for (int value : DailyGoalOptions.values()) {
            assertEquals(value, AppPreferences.resolveDailyGoal(value));
        }
        assertEquals(10, AppPreferences.resolveDailyGoal(-5));
        assertEquals(10, AppPreferences.resolveDailyGoal(0));
        assertEquals(10, AppPreferences.resolveDailyGoal(15));
        assertEquals(10, AppPreferences.resolveDailyGoal(101));
    }
}