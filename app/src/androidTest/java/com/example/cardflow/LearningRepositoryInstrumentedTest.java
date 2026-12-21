package com.example.cardflow;

import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;

import androidx.test.ext.junit.runners.AndroidJUnit4;
import androidx.test.platform.app.InstrumentationRegistry;

import org.junit.After;
import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;
import static org.junit.Assert.fail;

@RunWith(AndroidJUnit4.class)
public class LearningRepositoryInstrumentedTest {

    private static final String TEST_DATABASE = "cardflow-v3-repository-test.db";

    private Context context;
    private CardFlowDatabaseHelper helper;
    private LearningRepository repository;
    private long now;
    private int bookSortOrder;

    @Before
    public void setUp() {
        context = InstrumentationRegistry.getInstrumentation().getTargetContext();
        context.deleteDatabase(TEST_DATABASE);
        helper = new CardFlowDatabaseHelper(context, TEST_DATABASE, false);
        repository = new LearningRepository(helper, () -> now);
        now = 1_000L;
        bookSortOrder = 0;
    }

    @After
    public void tearDown() {
        repository.close();
        helper.close();
        context.deleteDatabase(TEST_DATABASE);
    }

    @Test
    public void roundCreationReusesActiveRoundAndIsolatesBooks() {
        long bookA = insertBook("test-a", "Test A");
        long a40 = insertWord(bookA, "a40", 40);
        long a10 = insertWord(bookA, "a10", 10);
        long a30 = insertWord(bookA, "a30", 30);
        long a20 = insertWord(bookA, "a20", 20);
        long bookB = insertBook("test-b", "Test B");
        long b2 = insertWord(bookB, "b2", 20);
        long b1 = insertWord(bookB, "b1", 10);
        long emptyBook = insertBook("test-empty", "Empty");

        LearningRound firstRound = repository.getOrCreateActiveRound(bookA, 3);
        assertNotNull(firstRound);
        assertEquals(1000L, firstRound.getCreatedAt());
        assertEquals(3, firstRound.getInitialCount());
        assertEquals(3, firstRound.getPendingCount());
        assertTrue(firstRound.isActive());

        RoundSnapshot firstSnapshot = repository.getRoundSnapshot(firstRound.getId());
        assertEquals(Arrays.asList(a10, a20, a30), pendingWordIds(firstSnapshot));

        now = 2_000L;
        LearningRound reusedRound = repository.getOrCreateActiveRound(bookA, 10);
        assertEquals(firstRound.getId(), reusedRound.getId());
        assertEquals(3, repository.getRoundSnapshot(reusedRound.getId()).getRound()
                .getInitialCount());
        assertEquals(1, queryLong("SELECT COUNT(*) FROM learning_rounds"
                + " WHERE book_id=? AND status='ACTIVE'", bookA));

        LearningRound bookBRound = repository.getOrCreateActiveRound(bookB, 10);
        assertNotNull(bookBRound);
        assertTrue(bookBRound.getId() != firstRound.getId());
        assertEquals(2, bookBRound.getInitialCount());
        RoundSnapshot bookBSnapshot = repository.getRoundSnapshot(bookBRound.getId());
        assertEquals(Arrays.asList(b1, b2), pendingWordIds(bookBSnapshot));
        assertEquals(3, repository.getRoundSnapshot(firstRound.getId())
                .getPendingItems().size());

        assertNull(repository.getOrCreateActiveRound(emptyBook, 5));
        assertEquals(2, queryLong("SELECT COUNT(*) FROM learning_rounds"));
        assertNull(repository.getRoundSnapshot(987654L));
        assertEquals(a40, queryLong("SELECT _id FROM words WHERE book_id=? AND source_order=40", bookA));
    }
    @Test
    public void recordMistakeRequeuesHeadAndRejectsStaleSubmission() {
        long bookId = insertBook("test-mistake", "Mistake");
        long firstId = insertWord(bookId, "first", 10);
        long secondId = insertWord(bookId, "second", 20);
        long thirdId = insertWord(bookId, "third", 30);
        LearningRound round = repository.getOrCreateActiveRound(bookId, 3);

        RoundSnapshot afterFirstMistake = repository.recordMistake(round.getId(), firstId);
        assertEquals(Arrays.asList(secondId, thirdId, firstId),
                pendingWordIds(afterFirstMistake));
        LearningRoundItem firstItem = findItem(afterFirstMistake, firstId);
        assertEquals(3, firstItem.getPendingOrder());
        assertEquals(1, firstItem.getRoundWrongCount());
        assertEquals(Long.valueOf(1000L), firstItem.getLastAttemptAt());
        assertFalse(firstItem.isConfirmed());
        assertEquals(1, queryLong("SELECT wrong_count FROM word_learning WHERE word_id=?", firstId));
        assertEquals(1000L, queryLong(
                "SELECT last_wrong_at FROM word_learning WHERE word_id=?", firstId));
        assertNull(queryNullableLong(
                "SELECT learned_at FROM word_learning WHERE word_id=?", firstId));

        now = 1_500L;
        assertThrowsIllegalState(() -> repository.recordMistake(round.getId(), firstId));
        assertEquals(1, queryLong("SELECT wrong_count FROM word_learning WHERE word_id=?", firstId));
        assertEquals(Arrays.asList(secondId, thirdId, firstId),
                pendingWordIds(repository.getRoundSnapshot(round.getId())));

        now = 2_000L;
        RoundSnapshot afterSecondMistake = repository.recordMistake(round.getId(), secondId);
        assertEquals(Arrays.asList(thirdId, firstId, secondId),
                pendingWordIds(afterSecondMistake));
        assertEquals(4, findItem(afterSecondMistake, secondId).getPendingOrder());
        assertEquals(Arrays.asList(2, 3, 4), pendingOrders(afterSecondMistake));
        assertEquals(1, queryLong("SELECT wrong_count FROM word_learning WHERE word_id=?", secondId));
        assertEquals(2000L, queryLong(
                "SELECT last_wrong_at FROM word_learning WHERE word_id=?", secondId));
    }

    @Test
    public void confirmKnownPersistsMasteryDailyStatsAndCompletesRound() {
        long bookId = insertBook("test-confirm", "Confirm");
        long firstId = insertWord(bookId, "first", 10);
        long secondId = insertWord(bookId, "second", 20);
        insertWord(bookId, "third", 30);
        String today = "2026-12-21";
        LearningRound round = repository.getOrCreateActiveRound(bookId, 2);

        repository.recordMistake(round.getId(), firstId);
        now = 2_000L;
        RoundSnapshot afterFirstConfirm = repository.confirmKnown(
                round.getId(), secondId, today, 2);
        assertTrue(afterFirstConfirm.getRound().isActive());
        assertEquals(1, afterFirstConfirm.getRound().getPendingCount());
        assertTrue(findItem(afterFirstConfirm, secondId).isConfirmed());
        assertEquals(Long.valueOf(2000L), findItem(afterFirstConfirm, secondId).getLastAttemptAt());
        assertFalse(findItem(afterFirstConfirm, firstId).isConfirmed());

        DailyBookStats partialStats = repository.getDailyBookStats(bookId, today);
        assertEquals(1, partialStats.getLearnedCount());
        assertFalse(partialStats.isCompleted());
        assertNull(partialStats.getGoalAtCompletion());
        assertNull(partialStats.getCompletedAt());

        now = 3_000L;
        RoundSnapshot completed = repository.confirmKnown(round.getId(), firstId, today, 2);
        assertTrue(completed.getRound().isCompleted());
        assertEquals(0, completed.getRound().getPendingCount());
        assertEquals(Long.valueOf(3000L), completed.getRound().getCompletedAt());
        assertTrue(findItem(completed, firstId).isConfirmed());
        assertEquals(3000L, queryLong(
                "SELECT learned_at FROM word_learning WHERE word_id=?", firstId));
        assertEquals(today, queryString(
                "SELECT learned_date FROM word_learning WHERE word_id=?", firstId));
        assertEquals(1, queryLong("SELECT wrong_count FROM word_learning WHERE word_id=?", firstId));
        assertEquals(1000L, queryLong(
                "SELECT last_wrong_at FROM word_learning WHERE word_id=?", firstId));

        DailyBookStats completedStats = repository.getDailyBookStats(bookId, today);
        assertEquals(2, completedStats.getLearnedCount());
        assertTrue(completedStats.isCompleted());
        assertEquals(Integer.valueOf(2), completedStats.getGoalAtCompletion());
        assertEquals(Long.valueOf(3000L), completedStats.getCompletedAt());
        BookLearningSummary summary = repository.getBookLearningSummary(bookId);
        assertEquals(3, summary.getTotalCount());
        assertEquals(2, summary.getMasteredCount());
        assertEquals(1, summary.getRemainingCount());

        now = 4_000L;
        DailyBookStats raisedGoal = repository.reconcileDailyCompletion(bookId, today, 10);
        assertTrue(raisedGoal.isCompleted());
        assertEquals(Integer.valueOf(2), raisedGoal.getGoalAtCompletion());
        assertEquals(Long.valueOf(3000L), raisedGoal.getCompletedAt());
        DailyBookStats loweredGoal = repository.reconcileDailyCompletion(bookId, today, 1);
        assertTrue(loweredGoal.isCompleted());
        assertEquals(Integer.valueOf(2), loweredGoal.getGoalAtCompletion());
        assertEquals(Long.valueOf(3000L), loweredGoal.getCompletedAt());
    }
    @Test
    public void reconcileCompletionHandlesLoweringAndRaisingGoal() {
        long bookId = insertBook("test-goal", "Goal");
        long firstId = insertWord(bookId, "first", 10);
        insertWord(bookId, "second", 20);
        insertWord(bookId, "third", 30);
        String today = "2026-12-21";
        LearningRound round = repository.getOrCreateActiveRound(bookId, 3);

        repository.confirmKnown(round.getId(), firstId, today, 3);
        DailyBookStats incomplete = repository.getDailyBookStats(bookId, today);
        assertEquals(1, incomplete.getLearnedCount());
        assertFalse(incomplete.isCompleted());
        HomeDashboardState initialDashboard = repository.getHomeDashboardState(bookId, today, 3);
        assertEquals(1, initialDashboard.getTodayLearned());
        assertFalse(initialDashboard.isTodayCompleted());
        assertEquals(0, initialDashboard.getStreakDays());
        assertEquals(2, initialDashboard.getRemainingWords());
        assertEquals(1, initialDashboard.getRemainingDays());
        assertTrue(initialDashboard.hasActiveRound());
        assertEquals(2, initialDashboard.getActiveRemaining());

        now = 2_000L;
        DailyBookStats raisedBeforeComplete = repository.reconcileDailyCompletion(bookId, today, 2);
        assertFalse(raisedBeforeComplete.isCompleted());
        assertNull(raisedBeforeComplete.getGoalAtCompletion());
        HomeDashboardState raisedDashboard = repository.getHomeDashboardState(bookId, today, 2);
        assertFalse(raisedDashboard.isTodayCompleted());
        assertEquals(1, raisedDashboard.getTodayLearned());
        assertEquals(0, raisedDashboard.getStreakDays());

        now = 3_000L;
        DailyBookStats loweredToReach = repository.reconcileDailyCompletion(bookId, today, 1);
        assertTrue(loweredToReach.isCompleted());
        assertEquals(Integer.valueOf(1), loweredToReach.getGoalAtCompletion());
        assertEquals(Long.valueOf(3000L), loweredToReach.getCompletedAt());
        HomeDashboardState loweredDashboard = repository.getHomeDashboardState(bookId, today, 1);
        assertTrue(loweredDashboard.isTodayCompleted());
        assertEquals(1, loweredDashboard.getStreakDays());
        assertEquals(2, loweredDashboard.getRemainingWords());
        assertEquals(2, loweredDashboard.getRemainingDays());
        assertEquals(1, loweredDashboard.getTodayLearned());

        now = 4_000L;
        DailyBookStats raisedAfterComplete = repository.reconcileDailyCompletion(bookId, today, 3);
        assertTrue(raisedAfterComplete.isCompleted());
        assertEquals(Integer.valueOf(1), raisedAfterComplete.getGoalAtCompletion());
        assertEquals(Long.valueOf(3000L), raisedAfterComplete.getCompletedAt());
        HomeDashboardState raisedAfterDashboard = repository.getHomeDashboardState(bookId, today, 3);
        assertTrue(raisedAfterDashboard.isTodayCompleted());
        assertEquals(1, raisedAfterDashboard.getStreakDays());
        assertEquals(1, raisedAfterDashboard.getRemainingDays());
    }
    @Test
    public void finishingWholeBookCompletesDayBelowGoal() {
        long bookId = insertBook("test-finished-book", "Finished Book");
        long firstId = insertWord(bookId, "only-one", 10);
        long secondId = insertWord(bookId, "only-two", 20);
        String today = "2026-12-21";
        LearningRound round = repository.getOrCreateActiveRound(bookId, 10);

        repository.confirmKnown(round.getId(), firstId, today, 10);
        assertFalse(repository.getDailyBookStats(bookId, today).isCompleted());

        now = 2_000L;
        RoundSnapshot snapshot = repository.confirmKnown(round.getId(), secondId, today, 10);
        assertTrue(snapshot.getRound().isCompleted());

        DailyBookStats stats = repository.getDailyBookStats(bookId, today);
        assertTrue(stats.isCompleted());
        assertEquals(2, stats.getLearnedCount());
        assertEquals(Integer.valueOf(10), stats.getGoalAtCompletion());

        HomeDashboardState finishedDashboard = repository.getHomeDashboardState(bookId, today, 10);
        assertTrue(finishedDashboard.isBookFinished());
        assertTrue(finishedDashboard.isTodayCompleted());
        assertEquals(2, finishedDashboard.getTodayLearned());
        assertEquals(0, finishedDashboard.getRemainingDays());
        assertEquals(1, finishedDashboard.getStreakDays());
        assertFalse(finishedDashboard.hasActiveRound());
        assertEquals(0, finishedDashboard.getActiveRemaining());
    }

    @Test
    public void queriesAggregateAcrossBooksAndDeduplicateStreakDates() {
        String dayOne = "2026-12-19";
        String dayTwo = "2026-12-20";
        String dayThree = "2026-12-21";
        long bookA = insertBook("test-query-a", "Query A");
        long a1 = insertWord(bookA, "a1", 10);
        long a2 = insertWord(bookA, "a2", 20);
        insertWord(bookA, "a3", 30);
        insertWord(bookA, "a4", 40);
        long bookB = insertBook("test-query-b", "Query B");
        long b1 = insertWord(bookB, "b1", 10);
        long b2 = insertWord(bookB, "b2", 20);

        LearningRound roundA = repository.getOrCreateActiveRound(bookA, 2);
        repository.confirmKnown(roundA.getId(), a1, dayOne, 2);
        repository.confirmKnown(roundA.getId(), a2, dayOne, 2);
        LearningRound roundB = repository.getOrCreateActiveRound(bookB, 2);
        repository.confirmKnown(roundB.getId(), b1, dayOne, 2);

        BookLearningSummary summaryA = repository.getBookLearningSummary(bookA);
        assertEquals(4, summaryA.getTotalCount());
        assertEquals(2, summaryA.getMasteredCount());
        assertEquals(2, summaryA.getRemainingCount());
        BookLearningSummary summaryB = repository.getBookLearningSummary(bookB);
        assertEquals(2, summaryB.getTotalCount());
        assertEquals(1, summaryB.getMasteredCount());
        assertEquals(1, summaryB.getRemainingCount());

        TodayBookState todayA = repository.getTodayBookState(bookA, dayOne, 2);
        TodayBookState todayB = repository.getTodayBookState(bookB, dayOne, 2);
        assertTrue(todayA.isCompleted());
        assertEquals(2, todayA.getLearnedCount());
        assertFalse(todayB.isCompleted());
        assertEquals(1, todayB.getLearnedCount());
        assertFalse(todayA.isBookFinished());

        HomeDashboardState dashboardA = repository.getHomeDashboardState(bookA, dayOne, 2);
        HomeDashboardState dashboardB = repository.getHomeDashboardState(bookB, dayOne, 2);
        assertTrue(dashboardA.isTodayCompleted());
        assertEquals(1, dashboardA.getStreakDays());
        assertFalse(dashboardA.hasActiveRound());
        assertEquals(0, dashboardA.getActiveRemaining());
        assertFalse(dashboardB.isTodayCompleted());
        assertEquals(1, dashboardB.getTodayLearned());
        assertTrue(dashboardB.hasActiveRound());
        assertEquals(1, dashboardB.getActiveRemaining());
        assertEquals(1, dashboardB.getRemainingWords());
        assertEquals(1, dashboardB.getRemainingDays());
        assertEquals(1, dashboardB.getStreakDays());

        repository.confirmKnown(roundB.getId(), b2, dayOne, 2);
        assertTrue(repository.getTodayBookState(bookB, dayOne, 2).isCompleted());
        assertEquals(Collections.singleton(LocalDate.parse(dayOne)),
                repository.getCompletedDates());

        insertCompletedDay(bookA, dayTwo, 1, 2, 5_000L);
        insertCompletedDay(bookB, dayTwo, 2, 2, 6_000L);
        insertCompletedDay(bookA, dayThree, 1, 2, 7_000L);

        Set<LocalDate> completedDates = repository.getCompletedDates();
        assertEquals(new LinkedHashSet<>(Arrays.asList(
                LocalDate.parse(dayOne), LocalDate.parse(dayTwo), LocalDate.parse(dayThree))),
                completedDates);
        assertEquals(3, completedDates.size());

        HomeDashboardState dashboard = repository.getHomeDashboardState(bookA, dayThree, 1);
        assertEquals(3, dashboard.getStreakDays());
        assertEquals(2, dashboard.getSummary().getRemainingCount());
        assertEquals(2, dashboard.getEstimatedDays());
        assertTrue(dashboard.getToday().isCompleted());
        assertEquals(1, dashboard.getToday().getLearnedCount());
    }
    @Test
    public void learnedReviewWordsSortByWrongCountRecencyAndSourceOrder() {
        long bookId = insertBook("test-review", "Review");
        long zeroLateSource = insertWord(bookId, "zero-late", 70);
        long zeroEarlySource = insertWord(bookId, "zero-early", 10);
        long one = insertWord(bookId, "one", 30);
        long twoOlder = insertWord(bookId, "two-older", 25);
        long twoSameTimeLaterSource = insertWord(bookId, "two-same-later", 40);
        long twoSameTimeEarlierSource = insertWord(bookId, "two-same-earlier", 15);
        long twoNewer = insertWord(bookId, "two-newer", 35);
        long twoNullLaterSource = insertWord(bookId, "two-null-later", 60);
        long twoNullEarlierSource = insertWord(bookId, "two-null-earlier", 5);
        long three = insertWord(bookId, "three", 50);
        long unlearned = insertWord(bookId, "unlearned", 1);

        insertLearningRow(zeroLateSource, 1_000L, "2026-12-20", 0, null);
        insertLearningRow(zeroEarlySource, 1_000L, "2026-12-20", 0, null);
        insertLearningRow(one, 1_000L, "2026-12-20", 1, 300L);
        insertLearningRow(twoOlder, 1_000L, "2026-12-20", 2, 100L);
        insertLearningRow(twoSameTimeLaterSource, 1_000L, "2026-12-20", 2, 500L);
        insertLearningRow(twoSameTimeEarlierSource, 1_000L, "2026-12-20", 2, 500L);
        insertLearningRow(twoNewer, 1_000L, "2026-12-20", 2, 700L);
        insertLearningRow(twoNullLaterSource, 1_000L, "2026-12-20", 2, null);
        insertLearningRow(twoNullEarlierSource, 1_000L, "2026-12-20", 2, null);
        insertLearningRow(three, 1_000L, "2026-12-20", 3, 50L);
        insertLearningRow(unlearned, null, null, 9, 999L);

        long otherBookId = insertBook("test-review-other", "Other Review");
        long otherBookWord = insertWord(otherBookId, "other", 1);
        insertLearningRow(otherBookWord, 1_000L, "2026-12-20", 7, 9999L);

        List<LearnedWordItem> reviewWords = repository.getLearnedReviewWords(bookId);
        assertEquals(Arrays.asList(
                three,
                twoNewer,
                twoSameTimeEarlierSource,
                twoSameTimeLaterSource,
                twoOlder,
                twoNullEarlierSource,
                twoNullLaterSource,
                one,
                zeroEarlySource,
                zeroLateSource), reviewIds(reviewWords));
        assertEquals(10, reviewWords.size());
        assertEquals(3, reviewWords.get(0).getWrongCount());
        assertEquals(Long.valueOf(50L), reviewWords.get(0).getLastWrongAt());
        assertEquals(Long.valueOf(700L), reviewWords.get(1).getLastWrongAt());
        assertEquals(15, reviewWords.get(2).getWord().getSourceOrder());
        assertEquals(40, reviewWords.get(3).getWord().getSourceOrder());
        assertNull(reviewWords.get(5).getLastWrongAt());
        assertNull(reviewWords.get(6).getLastWrongAt());
        assertEquals(1, reviewWords.get(7).getWrongCount());
        assertEquals(0, reviewWords.get(8).getWrongCount());
        assertFalse(reviewIds(reviewWords).contains(unlearned));
        assertFalse(reviewIds(reviewWords).contains(otherBookWord));
        assertTrue(repository.getLearnedReviewWords(insertBook("test-empty-review", "Empty Review"))
                .isEmpty());
    }
    @Test
    public void homeDashboardTracksMasteryTodayStatusAndActiveRound() {
        long bookId = insertBook("test-dashboard", "Dashboard");
        for (int i = 1; i <= 23; i++) {
            insertWord(bookId, "dashboard" + i, i * 10);
        }
        String today = "2026-12-21";

        HomeDashboardState initial = repository.getHomeDashboardState(bookId, today, 20);
        assertEquals(23, initial.getTotalWords());
        assertEquals(0, initial.getMasteredWords());
        assertEquals(23, initial.getRemainingWords());
        assertEquals(0, initial.getTodayLearned());
        assertFalse(initial.isTodayCompleted());
        assertFalse(initial.isBookFinished());
        assertEquals(2, initial.getRemainingDays());
        assertEquals(0, initial.getStreakDays());
        assertFalse(initial.hasActiveRound());
        assertEquals(0, initial.getActiveRemaining());

        LearningRound firstRound = repository.getOrCreateActiveRound(bookId, 20);
        assertEquals(20, firstRound.getInitialCount());
        HomeDashboardState active = repository.getHomeDashboardState(bookId, today, 20);
        assertTrue(active.hasActiveRound());
        assertEquals(20, active.getActiveRemaining());
        assertEquals(20, active.getActivePendingCount());
        assertFalse(active.isTodayCompleted());

        long firstWordId = repository.getRoundSnapshot(firstRound.getId())
                .getCurrentItem().getWordId();
        repository.confirmKnown(firstRound.getId(), firstWordId, today, 20);
        HomeDashboardState oneLearned = repository.getHomeDashboardState(bookId, today, 20);
        assertEquals(1, oneLearned.getMasteredWords());
        assertEquals(22, oneLearned.getRemainingWords());
        assertEquals(1, oneLearned.getTodayLearned());
        assertFalse(oneLearned.isTodayCompleted());
        assertEquals(2, oneLearned.getRemainingDays());
        assertTrue(oneLearned.hasActiveRound());
        assertEquals(19, oneLearned.getActiveRemaining());
        assertEquals(0, oneLearned.getStreakDays());

        while (true) {
            LearningRoundItem current = repository.getRoundSnapshot(firstRound.getId()).getCurrentItem();
            if (current == null) {
                break;
            }
            repository.confirmKnown(firstRound.getId(), current.getWordId(), today, 20);
        }
        HomeDashboardState roundDone = repository.getHomeDashboardState(bookId, today, 20);
        assertEquals(20, roundDone.getMasteredWords());
        assertEquals(3, roundDone.getRemainingWords());
        assertEquals(20, roundDone.getTodayLearned());
        assertTrue(roundDone.isTodayCompleted());
        assertEquals(1, roundDone.getRemainingDays());
        assertEquals(1, roundDone.getStreakDays());
        assertFalse(roundDone.hasActiveRound());
        assertEquals(0, roundDone.getActiveRemaining());
        assertFalse(roundDone.isBookFinished());

        LearningRound finalRound = repository.getOrCreateActiveRound(bookId, 20);
        assertEquals(3, finalRound.getInitialCount());
        while (true) {
            LearningRoundItem current = repository.getRoundSnapshot(finalRound.getId()).getCurrentItem();
            if (current == null) {
                break;
            }
            repository.confirmKnown(finalRound.getId(), current.getWordId(), today, 20);
        }
        HomeDashboardState finished = repository.getHomeDashboardState(bookId, today, 20);
        assertTrue(finished.isBookFinished());
        assertTrue(finished.isTodayCompleted());
        assertEquals(23, finished.getMasteredWords());
        assertEquals(23, finished.getTodayLearned());
        assertEquals(0, finished.getRemainingDays());
        assertEquals(1, finished.getStreakDays());
        assertFalse(finished.hasActiveRound());
        assertEquals(0, finished.getActiveRemaining());
    }
    @Test
    public void freshDatabaseUsesVersionFourSchemaWithoutLegacyTables() {
        List<String> tables = new ArrayList<>();
        SQLiteDatabase db = helper.getReadableDatabase();
        try (Cursor cursor = db.rawQuery(
                "SELECT name FROM sqlite_master WHERE type='table' ORDER BY name", null)) {
            while (cursor.moveToNext()) {
                tables.add(cursor.getString(0));
            }
        }

        assertEquals(4, db.getVersion());
        assertTrue(tables.contains("word_books"));
        assertTrue(tables.contains("words"));
        assertTrue(tables.contains("word_learning"));
        assertTrue(tables.contains("learning_rounds"));
        assertTrue(tables.contains("learning_round_items"));
        assertTrue(tables.contains("daily_book_stats"));
        assertFalse(tables.contains("word_progress"));
        assertFalse(tables.contains("study_sessions"));
        assertFalse(tables.contains("study_session_words"));
    }
    private long insertBook(String code, String name) {
        bookSortOrder++;
        ContentValues values = new ContentValues();
        values.put(CardFlowDatabaseHelper.COLUMN_CODE, code);
        values.put(CardFlowDatabaseHelper.COLUMN_NAME, name);
        values.put(CardFlowDatabaseHelper.COLUMN_SORT_ORDER, bookSortOrder);
        return helper.getWritableDatabase().insertOrThrow(
                CardFlowDatabaseHelper.TABLE_WORD_BOOKS, null, values);
    }

    private long insertWord(long bookId, String word, int sourceOrder) {
        ContentValues values = new ContentValues();
        values.put(CardFlowDatabaseHelper.COLUMN_BOOK_ID, bookId);
        values.put(CardFlowDatabaseHelper.COLUMN_WORD, word);
        values.put(CardFlowDatabaseHelper.COLUMN_NORMALIZED_WORD, word.toLowerCase());
        values.put(CardFlowDatabaseHelper.COLUMN_PHONETIC, "/" + word + "/");
        values.put(CardFlowDatabaseHelper.COLUMN_PART_OF_SPEECH, "n.");
        values.put(CardFlowDatabaseHelper.COLUMN_MEANING, "meaning-" + word);
        values.put(CardFlowDatabaseHelper.COLUMN_SOURCE_ORDER, sourceOrder);
        return helper.getWritableDatabase().insertOrThrow(
                CardFlowDatabaseHelper.TABLE_WORDS, null, values);
    }

    private void insertCompletedDay(long bookId, String date, int learnedCount,
                                    int goal, long completedAt) {
        ContentValues values = new ContentValues();
        values.put(CardFlowDatabaseHelper.COLUMN_BOOK_ID, bookId);
        values.put(CardFlowDatabaseHelper.COLUMN_STUDY_DATE, date);
        values.put(CardFlowDatabaseHelper.COLUMN_LEARNED_COUNT, learnedCount);
        values.put(CardFlowDatabaseHelper.COLUMN_COMPLETED, 1);
        values.put(CardFlowDatabaseHelper.COLUMN_GOAL_AT_COMPLETION, goal);
        values.put(CardFlowDatabaseHelper.COLUMN_COMPLETED_AT, completedAt);
        helper.getWritableDatabase().insertOrThrow(
                CardFlowDatabaseHelper.TABLE_DAILY_BOOK_STATS, null, values);
    }

    private void insertLearningRow(long wordId, Long learnedAt, String learnedDate,
                                   int wrongCount, Long lastWrongAt) {
        ContentValues values = new ContentValues();
        values.put(CardFlowDatabaseHelper.COLUMN_WORD_ID, wordId);
        if (learnedAt == null) {
            values.putNull(CardFlowDatabaseHelper.COLUMN_LEARNED_AT);
        } else {
            values.put(CardFlowDatabaseHelper.COLUMN_LEARNED_AT, learnedAt);
        }
        if (learnedDate == null) {
            values.putNull(CardFlowDatabaseHelper.COLUMN_LEARNED_DATE);
        } else {
            values.put(CardFlowDatabaseHelper.COLUMN_LEARNED_DATE, learnedDate);
        }
        values.put(CardFlowDatabaseHelper.COLUMN_WRONG_COUNT, wrongCount);
        if (lastWrongAt == null) {
            values.putNull(CardFlowDatabaseHelper.COLUMN_LAST_WRONG_AT);
        } else {
            values.put(CardFlowDatabaseHelper.COLUMN_LAST_WRONG_AT, lastWrongAt);
        }
        helper.getWritableDatabase().insertOrThrow(
                CardFlowDatabaseHelper.TABLE_WORD_LEARNING, null, values);
    }

    private long queryLong(String sql, long... args) {
        try (Cursor cursor = helper.getReadableDatabase().rawQuery(sql, stringArgs(args))) {
            assertTrue("Expected one row for: " + sql, cursor.moveToFirst());
            return cursor.getLong(0);
        }
    }

    private Long queryNullableLong(String sql, long... args) {
        try (Cursor cursor = helper.getReadableDatabase().rawQuery(sql, stringArgs(args))) {
            assertTrue("Expected one row for: " + sql, cursor.moveToFirst());
            return cursor.isNull(0) ? null : cursor.getLong(0);
        }
    }

    private String queryString(String sql, long... args) {
        try (Cursor cursor = helper.getReadableDatabase().rawQuery(sql, stringArgs(args))) {
            assertTrue("Expected one row for: " + sql, cursor.moveToFirst());
            return cursor.getString(0);
        }
    }

    private static String[] stringArgs(long... args) {
        if (args.length == 0) {
            return null;
        }
        String[] values = new String[args.length];
        for (int i = 0; i < args.length; i++) {
            values[i] = String.valueOf(args[i]);
        }
        return values;
    }

    private static List<Long> pendingWordIds(RoundSnapshot snapshot) {
        List<Long> ids = new ArrayList<>();
        for (LearningRoundItem item : snapshot.getPendingItems()) {
            ids.add(item.getWordId());
        }
        return ids;
    }

    private static List<Integer> pendingOrders(RoundSnapshot snapshot) {
        List<Integer> orders = new ArrayList<>();
        for (LearningRoundItem item : snapshot.getItems()) {
            if (!item.isConfirmed()) {
                orders.add(item.getPendingOrder());
            }
        }
        Collections.sort(orders);
        return orders;
    }

    private static LearningRoundItem findItem(RoundSnapshot snapshot, long wordId) {
        for (LearningRoundItem item : snapshot.getItems()) {
            if (item.getWordId() == wordId) {
                return item;
            }
        }
        throw new AssertionError("Missing round item: " + wordId);
    }

    private static List<Long> reviewIds(List<LearnedWordItem> words) {
        List<Long> ids = new ArrayList<>();
        for (LearnedWordItem word : words) {
            ids.add(word.getWord().getId());
        }
        return ids;
    }

    private static void assertThrowsIllegalState(Runnable action) {
        try {
            action.run();
            fail("Expected IllegalStateException");
        } catch (IllegalStateException expected) {
            assertNotNull(expected.getMessage());
        }
    }
}