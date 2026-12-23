package com.example.cardflow;

import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;

import java.time.LocalDate;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public final class LearningStatisticsRepository implements AutoCloseable {

    private final CardFlowDatabaseHelper helper;
    private final boolean ownsHelper;

    public LearningStatisticsRepository(Context context) {
        this(new CardFlowDatabaseHelper(context), true);
    }

    LearningStatisticsRepository(CardFlowDatabaseHelper helper) {
        this(helper, false);
    }

    private LearningStatisticsRepository(CardFlowDatabaseHelper helper, boolean ownsHelper) {
        if (helper == null) {
            throw new IllegalArgumentException("helper is required");
        }
        this.helper = helper;
        this.ownsHelper = ownsHelper;
    }

    public LearningStatisticsSnapshot getStatistics(long bookId, LocalDate today, int dailyGoal) {
        if (bookId <= 0 || today == null || dailyGoal <= 0) {
            throw new IllegalArgumentException("bookId, today and dailyGoal are required");
        }
        LearningRepository learningRepository = new LearningRepository(helper);
        BookLearningSummary summary = learningRepository.getBookLearningSummary(bookId);
        TodayBookState todayState = learningRepository.getTodayBookState(
                bookId, today.toString(), dailyGoal);
        int streakDays = DailyLearningCalculator.computeStreak(
                learningRepository.getCompletedDates(), today);

        SQLiteDatabase db = helper.getReadableDatabase();
        long totalWrongCount = queryTotalWrongCount(db, bookId);
        int completedDays = queryCompletedDays(db, bookId);
        Map<LocalDate, Integer> learnedByDate = queryDailyLearnedCounts(
                db, bookId, today.minusDays(6), today);
        List<DailyLearnedPoint> recentDays = StatisticsCalculator.recentSevenDays(
                today, learnedByDate);

        return new LearningStatisticsSnapshot(
                summary, todayState, streakDays, totalWrongCount, completedDays, recentDays);
    }

    private static long queryTotalWrongCount(SQLiteDatabase db, long bookId) {
        String sql = "SELECT COALESCE(SUM(wl." + CardFlowDatabaseHelper.COLUMN_WRONG_COUNT + "), 0)"
                + " FROM " + CardFlowDatabaseHelper.TABLE_WORDS + " w"
                + " LEFT JOIN " + CardFlowDatabaseHelper.TABLE_WORD_LEARNING + " wl ON wl."
                + CardFlowDatabaseHelper.COLUMN_WORD_ID + " = w."
                + CardFlowDatabaseHelper.COLUMN_ID
                + " WHERE w." + CardFlowDatabaseHelper.COLUMN_BOOK_ID + " = ?";
        try (Cursor cursor = db.rawQuery(sql, new String[]{String.valueOf(bookId)})) {
            if (!cursor.moveToFirst()) {
                throw new IllegalStateException("Wrong count aggregate returned no row");
            }
            return cursor.getLong(0);
        }
    }

    private static int queryCompletedDays(SQLiteDatabase db, long bookId) {
        String sql = "SELECT COUNT(*) FROM " + CardFlowDatabaseHelper.TABLE_DAILY_BOOK_STATS
                + " WHERE " + CardFlowDatabaseHelper.COLUMN_BOOK_ID + " = ? AND "
                + CardFlowDatabaseHelper.COLUMN_COMPLETED + " = 1";
        try (Cursor cursor = db.rawQuery(sql, new String[]{String.valueOf(bookId)})) {
            if (!cursor.moveToFirst()) {
                throw new IllegalStateException("Completed days count returned no row");
            }
            return cursor.getInt(0);
        }
    }

    private static Map<LocalDate, Integer> queryDailyLearnedCounts(
            SQLiteDatabase db, long bookId, LocalDate start, LocalDate end) {
        String sql = "SELECT " + CardFlowDatabaseHelper.COLUMN_STUDY_DATE + ", "
                + CardFlowDatabaseHelper.COLUMN_LEARNED_COUNT + " FROM "
                + CardFlowDatabaseHelper.TABLE_DAILY_BOOK_STATS
                + " WHERE " + CardFlowDatabaseHelper.COLUMN_BOOK_ID + " = ? AND "
                + CardFlowDatabaseHelper.COLUMN_STUDY_DATE + " BETWEEN ? AND ?";
        Map<LocalDate, Integer> counts = new HashMap<>();
        try (Cursor cursor = db.rawQuery(sql, new String[]{
                String.valueOf(bookId), start.toString(), end.toString()})) {
            while (cursor.moveToNext()) {
                counts.put(LocalDate.parse(cursor.getString(0)), cursor.getInt(1));
            }
        }
        return counts;
    }

    @Override
    public void close() {
        if (ownsHelper) {
            helper.close();
        }
    }
}
