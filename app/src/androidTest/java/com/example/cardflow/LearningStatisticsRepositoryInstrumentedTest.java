package com.example.cardflow;

import android.content.ContentValues;
import android.content.Context;

import androidx.test.ext.junit.runners.AndroidJUnit4;
import androidx.test.platform.app.InstrumentationRegistry;

import org.junit.After;
import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

@RunWith(AndroidJUnit4.class)
public class LearningStatisticsRepositoryInstrumentedTest {

    private static final String TEST_DATABASE = "cardflow-statistics-repository-test.db";
    private static final LocalDate TODAY = LocalDate.of(2026, 12, 23);

    private Context context;
    private CardFlowDatabaseHelper helper;
    private LearningStatisticsRepository repository;
    private int bookOrder;

    @Before
    public void setUp() {
        context = InstrumentationRegistry.getInstrumentation().getTargetContext();
        context.deleteDatabase(TEST_DATABASE);
        helper = new CardFlowDatabaseHelper(context, TEST_DATABASE, false);
        repository = new LearningStatisticsRepository(helper);
        bookOrder = 0;
    }

    @After
    public void tearDown() {
        repository.close();
        helper.close();
        context.deleteDatabase(TEST_DATABASE);
    }

    @Test
    public void returnsCurrentBookMetricsSevenDayTrendAndGlobalStreak() {
        long cet4 = insertBook("stat-cet4", "Statistics CET4");
        long cet6 = insertBook("stat-cet6", "Statistics CET6");

        long w1 = insertWord(cet4, "one", 1);
        long w2 = insertWord(cet4, "two", 2);
        long w3 = insertWord(cet4, "three", 3);
        long w4 = insertWord(cet4, "four", 4);
        insertWord(cet4, "five", 5);
        insertLearning(w1, true, 2);
        insertLearning(w2, true, 3);
        insertLearning(w3, true, 0);
        insertLearning(w4, false, 4);

        long cet6Word = insertWord(cet6, "other", 1);
        insertLearning(cet6Word, true, 5);
        insertDaily(cet6, LocalDate.of(2026, 12, 10), 9, true);

        insertDaily(cet4, LocalDate.of(2026, 12, 17), 1, false);
        insertDaily(cet4, LocalDate.of(2026, 12, 18), 2, true);
        insertDaily(cet4, LocalDate.of(2026, 12, 20), 5, true);
        insertDaily(cet4, LocalDate.of(2026, 12, 21), 7, true);
        insertDaily(cet4, LocalDate.of(2026, 12, 22), 3, true);
        insertDaily(cet4, LocalDate.of(2026, 12, 23), 4, false);

        LearningStatisticsSnapshot snapshot = repository.getStatistics(cet4, TODAY, 10);

        assertEquals(cet4, snapshot.getBookId());
        assertEquals(5, snapshot.getSummary().getTotalCount());
        assertEquals(3, snapshot.getSummary().getMasteredCount());
        assertEquals(4, snapshot.getTodayState().getLearnedCount());
        assertEquals(10, snapshot.getTodayState().getDailyGoal());
        assertFalse(snapshot.getTodayState().isCompleted());
        assertEquals(3, snapshot.getStreakDays());
        assertEquals(9L, snapshot.getTotalWrongCount());
        assertEquals(4, snapshot.getCompletedDays());
        assertEquals(LocalDate.of(2026, 12, 17), snapshot.getRecentDays().get(0).getDate());
        assertEquals(TODAY, snapshot.getRecentDays().get(6).getDate());
        assertEquals(Arrays.asList(1, 2, 0, 5, 7, 3, 4), counts(snapshot.getRecentDays()));

        LearningStatisticsSnapshot otherBook = repository.getStatistics(cet6, TODAY, 10);
        assertEquals(cet6, otherBook.getBookId());
        assertEquals(1, otherBook.getSummary().getTotalCount());
        assertEquals(1, otherBook.getSummary().getMasteredCount());
        assertEquals(5L, otherBook.getTotalWrongCount());
        assertEquals(1, otherBook.getCompletedDays());
        assertEquals(0, otherBook.getTodayState().getLearnedCount());
        assertFalse(otherBook.getTodayState().isCompleted());
        assertEquals(3, otherBook.getStreakDays());
        assertEquals(Arrays.asList(0, 0, 0, 0, 0, 0, 0), counts(otherBook.getRecentDays()));
    }

    @Test
    public void emptyBookReturnsZeroMetricsAndSevenZeroDays() {
        long emptyBook = insertBook("stat-empty", "Statistics Empty");

        LearningStatisticsSnapshot snapshot = repository.getStatistics(emptyBook, TODAY, 5);

        assertEquals(0, snapshot.getSummary().getTotalCount());
        assertEquals(0, snapshot.getSummary().getMasteredCount());
        assertEquals(0, snapshot.getTodayState().getLearnedCount());
        assertFalse(snapshot.getTodayState().isCompleted());
        assertEquals(0, snapshot.getStreakDays());
        assertEquals(0L, snapshot.getTotalWrongCount());
        assertEquals(0, snapshot.getCompletedDays());
        assertEquals(Arrays.asList(0, 0, 0, 0, 0, 0, 0), counts(snapshot.getRecentDays()));
        assertTrue(snapshot.getRecentDays().get(0).getDate().equals(LocalDate.of(2026, 12, 17)));
        assertEquals(TODAY, snapshot.getRecentDays().get(6).getDate());
    }

    private long insertBook(String code, String name) {
        ContentValues values = new ContentValues();
        values.put(CardFlowDatabaseHelper.COLUMN_CODE, code);
        values.put(CardFlowDatabaseHelper.COLUMN_NAME, name);
        values.put(CardFlowDatabaseHelper.COLUMN_SORT_ORDER, bookOrder++);
        return helper.getWritableDatabase().insertOrThrow(
                CardFlowDatabaseHelper.TABLE_WORD_BOOKS, null, values);
    }

    private long insertWord(long bookId, String word, int sourceOrder) {
        ContentValues values = new ContentValues();
        values.put(CardFlowDatabaseHelper.COLUMN_BOOK_ID, bookId);
        values.put(CardFlowDatabaseHelper.COLUMN_WORD, word);
        values.put(CardFlowDatabaseHelper.COLUMN_NORMALIZED_WORD, word);
        values.put(CardFlowDatabaseHelper.COLUMN_PHONETIC, "");
        values.put(CardFlowDatabaseHelper.COLUMN_PART_OF_SPEECH, "");
        values.put(CardFlowDatabaseHelper.COLUMN_MEANING, "meaning-" + word);
        values.put(CardFlowDatabaseHelper.COLUMN_SOURCE_ORDER, sourceOrder);
        return helper.getWritableDatabase().insertOrThrow(
                CardFlowDatabaseHelper.TABLE_WORDS, null, values);
    }

    private void insertLearning(long wordId, boolean mastered, int wrongCount) {
        ContentValues values = new ContentValues();
        values.put(CardFlowDatabaseHelper.COLUMN_WORD_ID, wordId);
        if (mastered) {
            values.put(CardFlowDatabaseHelper.COLUMN_LEARNED_AT, 1_000L);
            values.put(CardFlowDatabaseHelper.COLUMN_LEARNED_DATE, "2026-12-20");
        }
        values.put(CardFlowDatabaseHelper.COLUMN_WRONG_COUNT, wrongCount);
        if (wrongCount > 0) {
            values.put(CardFlowDatabaseHelper.COLUMN_LAST_WRONG_AT, 1_500L);
        }
        helper.getWritableDatabase().insertOrThrow(
                CardFlowDatabaseHelper.TABLE_WORD_LEARNING, null, values);
    }

    private void insertDaily(long bookId, LocalDate date, int learnedCount, boolean completed) {
        ContentValues values = new ContentValues();
        values.put(CardFlowDatabaseHelper.COLUMN_BOOK_ID, bookId);
        values.put(CardFlowDatabaseHelper.COLUMN_STUDY_DATE, date.toString());
        values.put(CardFlowDatabaseHelper.COLUMN_LEARNED_COUNT, learnedCount);
        values.put(CardFlowDatabaseHelper.COLUMN_COMPLETED, completed ? 1 : 0);
        if (completed) {
            values.put(CardFlowDatabaseHelper.COLUMN_GOAL_AT_COMPLETION, 10);
            values.put(CardFlowDatabaseHelper.COLUMN_COMPLETED_AT, 2_000L);
        }
        helper.getWritableDatabase().insertOrThrow(
                CardFlowDatabaseHelper.TABLE_DAILY_BOOK_STATS, null, values);
    }

    private static List<Integer> counts(List<DailyLearnedPoint> points) {
        List<Integer> counts = new ArrayList<>();
        for (DailyLearnedPoint point : points) {
            counts.add(point.getLearnedCount());
        }
        return counts;
    }
}
