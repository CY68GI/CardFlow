package com.example.cardflow;

import android.content.Context;
import android.content.SharedPreferences;

public final class AppPreferences {

    static final String PREFS_NAME = "cardflow_prefs";
    static final String KEY_ONBOARDING_COMPLETED = "onboarding_completed";
    static final String KEY_SELECTED_BOOK_CODE = "selected_book_code";
    static final String KEY_DAILY_GOAL = "daily_goal";

    private final SharedPreferences preferences;

    public AppPreferences(SharedPreferences preferences) {
        this.preferences = preferences;
    }

    public static AppPreferences from(Context context) {
        return new AppPreferences(context.getApplicationContext()
                .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE));
    }

    public boolean isOnboardingCompleted() {
        return preferences.getBoolean(KEY_ONBOARDING_COMPLETED, false);
    }

    public void setOnboardingCompleted(boolean completed) {
        preferences.edit().putBoolean(KEY_ONBOARDING_COMPLETED, completed).apply();
    }

    public String getSelectedBookCode() {
        try {
            return resolveBookCode(preferences.getString(
                    KEY_SELECTED_BOOK_CODE, DailyGoalOptions.BOOK_CET4));
        } catch (ClassCastException invalidStoredValue) {
            return DailyGoalOptions.BOOK_CET4;
        }
    }

    public void setSelectedBookCode(String bookCode) {
        if (!DailyGoalOptions.isValidBookCode(bookCode)) {
            throw new IllegalArgumentException("Unsupported book code: " + bookCode);
        }
        preferences.edit().putString(KEY_SELECTED_BOOK_CODE, bookCode).apply();
    }

    public int getDailyGoal() {
        try {
            return resolveDailyGoal(preferences.getInt(
                    KEY_DAILY_GOAL, DailyGoalOptions.DEFAULT));
        } catch (ClassCastException invalidStoredValue) {
            return DailyGoalOptions.DEFAULT;
        }
    }

    public void setDailyGoal(int dailyGoal) {
        if (!DailyGoalOptions.isValid(dailyGoal)) {
            throw new IllegalArgumentException("Unsupported daily goal: " + dailyGoal);
        }
        preferences.edit().putInt(KEY_DAILY_GOAL, dailyGoal).apply();
    }

    public void completeOnboarding(String bookCode, int dailyGoal) {
        if (!DailyGoalOptions.isValidBookCode(bookCode)) {
            throw new IllegalArgumentException("Unsupported book code: " + bookCode);
        }
        if (!DailyGoalOptions.isValid(dailyGoal)) {
            throw new IllegalArgumentException("Unsupported daily goal: " + dailyGoal);
        }
        preferences.edit()
                .putString(KEY_SELECTED_BOOK_CODE, bookCode)
                .putInt(KEY_DAILY_GOAL, dailyGoal)
                .putBoolean(KEY_ONBOARDING_COMPLETED, true)
                .apply();
    }

    static String resolveBookCode(String storedBookCode) {
        return DailyGoalOptions.isValidBookCode(storedBookCode)
                ? storedBookCode
                : DailyGoalOptions.BOOK_CET4;
    }

    static int resolveDailyGoal(int storedDailyGoal) {
        return DailyGoalOptions.isValid(storedDailyGoal)
                ? storedDailyGoal
                : DailyGoalOptions.DEFAULT;
    }
}