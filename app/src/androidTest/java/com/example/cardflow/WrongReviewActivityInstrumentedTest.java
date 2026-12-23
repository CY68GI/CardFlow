package com.example.cardflow;

import android.app.Activity;
import android.app.Instrumentation;
import android.content.ContentValues;
import android.content.Context;
import android.content.Intent;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.os.SystemClock;
import android.view.View;
import android.widget.ListView;
import android.widget.RadioButton;
import android.widget.TextView;

import androidx.test.ext.junit.runners.AndroidJUnit4;
import androidx.test.platform.app.InstrumentationRegistry;

import com.google.android.material.bottomnavigation.BottomNavigationView;
import com.google.android.material.button.MaterialButton;

import org.junit.After;
import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;

import java.time.LocalDate;
import java.util.Arrays;
import java.util.List;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;
import static org.junit.Assert.fail;

@RunWith(AndroidJUnit4.class)
public class WrongReviewActivityInstrumentedTest {

    private Instrumentation instrumentation;
    private Context context;
    private Activity activity;

    @Before
    public void setUp() {
        instrumentation = InstrumentationRegistry.getInstrumentation();
        context = instrumentation.getTargetContext();
        context.deleteDatabase(CardFlowDatabaseHelper.DATABASE_NAME);
        context.getSharedPreferences(AppPreferences.PREFS_NAME, Context.MODE_PRIVATE)
                .edit().clear().commit();
        AppPreferences.from(context).completeOnboarding(
                DailyGoalOptions.BOOK_CET4, DailyGoalOptions.DEFAULT);
    }

    @After
    public void tearDown() {
        if (activity != null && !activity.isFinishing()) {
            final Activity activityToFinish = activity;
            instrumentation.runOnMainSync(activityToFinish::finish);
            instrumentation.waitForIdleSync();
        }
        activity = null;
        context.deleteDatabase(CardFlowDatabaseHelper.DATABASE_NAME);
        context.getSharedPreferences(AppPreferences.PREFS_NAME, Context.MODE_PRIVATE)
                .edit().clear().commit();
    }

    @Test
    public void practiceTabShowsFiveEntriesCurrentBookCountAndEmptyState() {
        CardFlowDatabaseHelper helper = openHelper();
        try {
            long cet4 = insertBook(helper, DailyGoalOptions.BOOK_CET4, "CET4", 0);
            long cet6 = insertBook(helper, DailyGoalOptions.BOOK_CET6, "CET6", 1);
            long a = insertWord(helper, cet4, "alpha", "阿尔法", 0);
            long b = insertWord(helper, cet4, "beta", "贝塔", 1);
            long c = insertWord(helper, cet4, "gamma", "伽马", 2);
            long d = insertWord(helper, cet4, "delta", "德尔塔", 3);
            insertLearning(helper, a, true, 2, 100L);
            insertLearning(helper, b, true, 1, 200L);
            insertLearning(helper, c, true, 0, 300L);
            insertLearning(helper, d, false, 5, 400L);
            long e = insertWord(helper, cet6, "echo", "回声", 0);
            long f = insertWord(helper, cet6, "foxtrot", "狐步", 1);
            insertLearning(helper, e, true, 0, 100L);
            insertLearning(helper, f, false, 4, 200L);
        } finally {
            helper.close();
        }

        activity = launchMainActivity();
        final BottomNavigationView navigation = activity.findViewById(R.id.bottom_navigation);
        final View practice = activity.findViewById(R.id.practice_container);
        final TextView countText = activity.findViewById(R.id.practice_wrong_count_text);
        final MaterialButton startButton = activity.findViewById(R.id.practice_wrong_start_button);
        waitFor("home with five bottom entries", () -> activity.findViewById(R.id.home_container)
                .getVisibility() == View.VISIBLE && navigation.getMenu().size() == 5);

        instrumentation.runOnMainSync(() -> {
            assertEquals(R.id.nav_home, navigation.getMenu().getItem(0).getItemId());
            assertEquals(R.id.nav_search, navigation.getMenu().getItem(1).getItemId());
            assertEquals(R.id.nav_statistics, navigation.getMenu().getItem(2).getItemId());
            assertEquals(R.id.nav_practice, navigation.getMenu().getItem(3).getItemId());
            assertEquals(R.id.nav_settings, navigation.getMenu().getItem(4).getItemId());
            navigation.setSelectedItemId(R.id.nav_practice);
        });
        waitFor("practice tab should show two eligible CET4 words", () ->
                practice.getVisibility() == View.VISIBLE
                        && startButton.isEnabled()
                        && "可复习 2 词".contentEquals(countText.getText()));
        instrumentation.runOnMainSync(() -> {
            assertEquals(R.id.nav_practice, navigation.getSelectedItemId());
            assertEquals("当前词书：CET4", text(R.id.practice_book_text));
            assertEquals(View.VISIBLE, navigation.getVisibility());
        });

        instrumentation.runOnMainSync(() -> navigation.setSelectedItemId(R.id.nav_settings));
        instrumentation.waitForIdleSync();
        final RadioButton cet6 = activity.findViewById(R.id.settings_cet6);
        instrumentation.runOnMainSync(cet6::performClick);
        instrumentation.waitForIdleSync();
        instrumentation.runOnMainSync(() -> navigation.setSelectedItemId(R.id.nav_practice));
        waitFor("CET6 should show no eligible wrong words", () ->
                practice.getVisibility() == View.VISIBLE
                        && "当前词书：CET6".contentEquals(text(R.id.practice_book_text))
                        && "暂无错词".contentEquals(countText.getText())
                        && !startButton.isEnabled());
    }

    @Test
    public void wrongReviewInteractionsDoubleClickPersistAndComplete() {
        CardFlowDatabaseHelper helper = openHelper();
        long bookId;
        long betaId;
        try {
            bookId = insertBook(helper, DailyGoalOptions.BOOK_CET4, "CET4", 0);
            insertBook(helper, DailyGoalOptions.BOOK_CET6, "CET6", 1);
            long alpha = insertWord(helper, bookId, "alpha", "阿尔法", 0);
            betaId = insertWord(helper, bookId, "beta", "贝塔", 1);
            long gamma = insertWord(helper, bookId, "gamma", "伽马", 2);
            long delta = insertWord(helper, bookId, "delta", "德尔塔", 3);
            insertLearning(helper, alpha, true, 3, 300L);
            insertLearning(helper, betaId, true, 2, 200L);
            insertLearning(helper, gamma, true, 0, null);
            insertLearning(helper, delta, false, 5, 400L);
            insertDaily(helper, bookId, LocalDate.now().minusDays(1), 2, true);
            insertDaily(helper, bookId, LocalDate.now(), 2, false);
            LearningRepository learning = new LearningRepository(helper, () -> 1_000L);
            try {
                learning.getOrCreateActiveRound(bookId, 10);
            } finally {
                learning.close();
            }
        } finally {
            helper.close();
        }
        String nonWrongBefore = snapshotNonWrongState();
        String prefsBefore = snapshotPreferences();

        activity = launchWrongReview(bookId);
        final View card = activity.findViewById(R.id.wrong_review_card_container);
        final View frontActions = activity.findViewById(R.id.wrong_review_front_actions);
        final View answerActions = activity.findViewById(R.id.wrong_review_answer_actions);
        final TextView wordText = activity.findViewById(R.id.wrong_review_word_text);
        final TextView phoneticText = activity.findViewById(R.id.wrong_review_phonetic_text);
        final TextView partOfSpeechText = activity.findViewById(R.id.wrong_review_part_of_speech_text);
        final TextView meaningText = activity.findViewById(R.id.wrong_review_meaning_text);
        final MaterialButton reveal = activity.findViewById(R.id.wrong_review_reveal_button);
        final MaterialButton forgot = activity.findViewById(R.id.wrong_review_forgot_button);
        final MaterialButton remembered = activity.findViewById(R.id.wrong_review_remembered_button);

        waitFor("first wrong word front", () -> card.getVisibility() == View.VISIBLE
                && "alpha".contentEquals(wordText.getText())
                && answerActions.getVisibility() == View.GONE);
        instrumentation.runOnMainSync(() -> {
            assertEquals("待复习 2 / 2 词", text(R.id.wrong_review_progress_text));
            assertEquals("alpha", wordText.getText().toString());
            assertEquals("/ˈælfə/", phoneticText.getText().toString());
            assertEquals(View.VISIBLE, phoneticText.getVisibility());
            assertEquals(View.GONE, partOfSpeechText.getVisibility());
            assertEquals(View.GONE, meaningText.getVisibility());
            assertEquals(View.VISIBLE, frontActions.getVisibility());
            assertEquals(View.GONE, answerActions.getVisibility());
            reveal.performClick();
        });
        instrumentation.runOnMainSync(() -> {
            assertEquals(View.VISIBLE, meaningText.getVisibility());
            assertEquals("阿尔法", meaningText.getText().toString());
            assertEquals(View.VISIBLE, partOfSpeechText.getVisibility());
            assertEquals(View.VISIBLE, answerActions.getVisibility());
            assertEquals(View.GONE, frontActions.getVisibility());
            forgot.performClick();
            forgot.performClick();
        });

        waitFor("forgotten alpha moves to tail and beta appears", () ->
                card.getVisibility() == View.VISIBLE
                        && "beta".contentEquals(wordText.getText())
                        && answerActions.getVisibility() == View.GONE);
        long alphaLastWrong = queryLong(
                "SELECT last_wrong_at FROM word_learning WHERE word_id=(SELECT _id FROM words WHERE book_id=? AND word=?) AND learned_at IS NOT NULL",
                String.valueOf(bookId), "alpha");
        instrumentation.runOnMainSync(() -> {
            assertEquals("待复习 2 / 2 词", text(R.id.wrong_review_progress_text));
            assertEquals(View.GONE, meaningText.getVisibility());
        });
        assertEquals(4L, queryWrongCount(bookId, "alpha"));
        assertTrue(alphaLastWrong > 300L);
        assertEquals(2L, queryWrongCount(bookId, "beta"));
        assertEquals(200L, queryWrongLast(bookId, "beta"));
        assertEquals(nonWrongBefore, snapshotNonWrongState());
        assertEquals(prefsBefore, snapshotPreferences());

        instrumentation.runOnMainSync(() -> {
            reveal.performClick();
            remembered.performClick();
            remembered.performClick();
        });
        waitFor("remembered beta leaves only alpha pending", () ->
                card.getVisibility() == View.VISIBLE
                        && "alpha".contentEquals(wordText.getText())
                        && "待复习 1 / 2 词".contentEquals(text(R.id.wrong_review_progress_text)));
        assertEquals(2L, queryWrongCount(bookId, "beta"));
        assertEquals(200L, queryWrongLast(bookId, "beta"));

        instrumentation.runOnMainSync(() -> {
            reveal.performClick();
            remembered.performClick();
        });
        waitFor("all remembered shows completion", () ->
                activity.findViewById(R.id.wrong_review_complete_container).getVisibility()
                        == View.VISIBLE);
        final ListView completeList = activity.findViewById(R.id.wrong_review_complete_list);
        final WordSummaryAdapter adapter = (WordSummaryAdapter) completeList.getAdapter();
        instrumentation.runOnMainSync(() -> {
            assertEquals(View.GONE, card.getVisibility());
            assertEquals(2, adapter.getCount());
            assertEquals("alpha", adapter.getItem(0).getWord());
            assertEquals("阿尔法", adapter.getItem(0).getMeaning());
            assertEquals("beta", adapter.getItem(1).getWord());
            assertEquals("贝塔", adapter.getItem(1).getMeaning());
            assertEquals(View.VISIBLE,
                    activity.findViewById(R.id.wrong_review_back_button).getVisibility());
        });
        assertEquals(4L, queryWrongCount(bookId, "alpha"));
        long alphaLastAfterComplete = queryWrongLast(bookId, "alpha");
        assertEquals(alphaLastWrong, alphaLastAfterComplete);
        assertEquals(nonWrongBefore, snapshotNonWrongState());
        assertEquals(prefsBefore, snapshotPreferences());

        final MaterialButton back = activity.findViewById(R.id.wrong_review_back_button);
        instrumentation.runOnMainSync(back::performClick);
        instrumentation.waitForIdleSync();
        assertTrue(activity.isFinishing());
        activity = null;
    }

    @Test
    public void rebuiltActivityStartsFreshRoundAndKeepsPersistedMistake() {
        CardFlowDatabaseHelper helper = openHelper();
        long bookId;
        try {
            bookId = insertBook(helper, DailyGoalOptions.BOOK_CET4, "CET4", 0);
            insertBook(helper, DailyGoalOptions.BOOK_CET6, "CET6", 1);
            long alpha = insertWord(helper, bookId, "alpha", "阿尔法", 0);
            long beta = insertWord(helper, bookId, "beta", "贝塔", 1);
            insertLearning(helper, alpha, true, 3, 300L);
            insertLearning(helper, beta, true, 2, 200L);
        } finally {
            helper.close();
        }
        String nonWrongBefore = snapshotNonWrongState();
        String prefsBefore = snapshotPreferences();

        activity = launchWrongReview(bookId);
        final View card = activity.findViewById(R.id.wrong_review_card_container);
        final View answerActions = activity.findViewById(R.id.wrong_review_answer_actions);
        final TextView wordText = activity.findViewById(R.id.wrong_review_word_text);
        final MaterialButton reveal = activity.findViewById(R.id.wrong_review_reveal_button);
        final MaterialButton forgot = activity.findViewById(R.id.wrong_review_forgot_button);
        waitFor("alpha front", () -> card.getVisibility() == View.VISIBLE
                && "alpha".contentEquals(wordText.getText()));
        instrumentation.runOnMainSync(() -> {
            reveal.performClick();
            forgot.performClick();
        });
        waitFor("beta appears after alpha forgotten", () -> card.getVisibility() == View.VISIBLE
                && "beta".contentEquals(wordText.getText())
                && answerActions.getVisibility() == View.GONE);
        assertEquals(4L, queryWrongCount(bookId, "alpha"));

        final Activity first = activity;
        instrumentation.runOnMainSync(first::finish);
        instrumentation.waitForIdleSync();
        activity = launchWrongReview(bookId);
        waitFor("new activity rebuilds fresh round from database", () ->
                activity.findViewById(R.id.wrong_review_card_container).getVisibility() == View.VISIBLE
                        && "alpha".contentEquals(((TextView) activity.findViewById(
                                R.id.wrong_review_word_text)).getText())
                        && "待复习 2 / 2 词".contentEquals(((TextView) activity.findViewById(
                                R.id.wrong_review_progress_text)).getText()));
        instrumentation.runOnMainSync(() -> {
            assertEquals(View.GONE,
                    activity.findViewById(R.id.wrong_review_answer_actions).getVisibility());
            assertEquals(View.GONE,
                    activity.findViewById(R.id.wrong_review_meaning_text).getVisibility());
            assertEquals(4L, queryWrongCount(bookId, "alpha"));
        });
        assertEquals(nonWrongBefore, snapshotNonWrongState());
        assertEquals(prefsBefore, snapshotPreferences());
    }

    @Test
    public void saveFailureKeepsCurrentWordRetryableAndDoesNotAdvance() {
        CardFlowDatabaseHelper helper = openHelper();
        long bookId;
        long alphaId;
        try {
            bookId = insertBook(helper, DailyGoalOptions.BOOK_CET4, "CET4", 0);
            insertBook(helper, DailyGoalOptions.BOOK_CET6, "CET6", 1);
            alphaId = insertWord(helper, bookId, "alpha", "阿尔法", 0);
            long beta = insertWord(helper, bookId, "beta", "贝塔", 1);
            insertLearning(helper, alphaId, true, 3, 300L);
            insertLearning(helper, beta, true, 2, 200L);
            helper.getWritableDatabase().execSQL(
                    "CREATE TRIGGER fail_wrong_review_update BEFORE UPDATE OF wrong_count"
                            + " ON word_learning WHEN NEW.word_id = " + alphaId
                            + " BEGIN SELECT RAISE(ABORT, 'forced failure'); END");
        } finally {
            helper.close();
        }

        activity = launchWrongReview(bookId);
        final View card = activity.findViewById(R.id.wrong_review_card_container);
        final View answerActions = activity.findViewById(R.id.wrong_review_answer_actions);
        final TextView wordText = activity.findViewById(R.id.wrong_review_word_text);
        final TextView meaningText = activity.findViewById(R.id.wrong_review_meaning_text);
        final MaterialButton reveal = activity.findViewById(R.id.wrong_review_reveal_button);
        final MaterialButton forgot = activity.findViewById(R.id.wrong_review_forgot_button);
        final MaterialButton remembered = activity.findViewById(R.id.wrong_review_remembered_button);
        waitFor("alpha front before forced failure", () -> card.getVisibility() == View.VISIBLE
                && "alpha".contentEquals(wordText.getText()));
        instrumentation.runOnMainSync(() -> {
            reveal.performClick();
            forgot.performClick();
            remembered.performClick();
        });
        waitFor("failed save returns to revealed state with buttons retryable", () ->
                card.getVisibility() == View.VISIBLE
                        && "alpha".contentEquals(wordText.getText())
                        && answerActions.getVisibility() == View.VISIBLE
                        && meaningText.getVisibility() == View.VISIBLE
                        && forgot.isEnabled() && remembered.isEnabled());
        instrumentation.runOnMainSync(() -> {
            assertEquals("待复习 2 / 2 词", text(R.id.wrong_review_progress_text));
            assertEquals("阿尔法", meaningText.getText().toString());
        });
        assertEquals(3L, queryWrongCount(bookId, "alpha"));
        assertEquals(300L, queryWrongLast(bookId, "alpha"));

        CardFlowDatabaseHelper repair = openHelper();
        try {
            repair.getWritableDatabase().execSQL("DROP TRIGGER fail_wrong_review_update");
        } finally {
            repair.close();
        }
        instrumentation.runOnMainSync(forgot::performClick);
        waitFor("retry succeeds and advances to beta", () ->
                card.getVisibility() == View.VISIBLE
                        && "beta".contentEquals(wordText.getText())
                        && answerActions.getVisibility() == View.GONE);
        assertEquals(4L, queryWrongCount(bookId, "alpha"));
        assertTrue(queryWrongLast(bookId, "alpha") > 300L);
        assertEquals(2L, queryWrongCount(bookId, "beta"));
    }

    private Activity launchMainActivity() {
        Intent intent = new Intent(context, MainActivity.class);
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
        Activity started = instrumentation.startActivitySync(intent);
        instrumentation.waitForIdleSync();
        return started;
    }

    private Activity launchWrongReview(long bookId) {
        Intent intent = new Intent(context, WrongReviewActivity.class);
        intent.putExtra(WrongReviewActivity.EXTRA_BOOK_ID, bookId);
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
        Activity started = instrumentation.startActivitySync(intent);
        instrumentation.waitForIdleSync();
        return started;
    }

    private CardFlowDatabaseHelper openHelper() {
        return new CardFlowDatabaseHelper(
                context, CardFlowDatabaseHelper.DATABASE_NAME, false);
    }

    private long insertBook(CardFlowDatabaseHelper helper, String code, String name, int order) {
        ContentValues values = new ContentValues();
        values.put(CardFlowDatabaseHelper.COLUMN_CODE, code);
        values.put(CardFlowDatabaseHelper.COLUMN_NAME, name);
        values.put(CardFlowDatabaseHelper.COLUMN_SORT_ORDER, order);
        return helper.getWritableDatabase().insertOrThrow(
                CardFlowDatabaseHelper.TABLE_WORD_BOOKS, null, values);
    }

    private long insertWord(CardFlowDatabaseHelper helper, long bookId, String word,
                            String meaning, int order) {
        ContentValues values = new ContentValues();
        values.put(CardFlowDatabaseHelper.COLUMN_BOOK_ID, bookId);
        values.put(CardFlowDatabaseHelper.COLUMN_WORD, word);
        values.put(CardFlowDatabaseHelper.COLUMN_NORMALIZED_WORD, word);
        values.put(CardFlowDatabaseHelper.COLUMN_PHONETIC,
                "alpha".equals(word) ? "/ˈælfə/" : "");
        values.put(CardFlowDatabaseHelper.COLUMN_PART_OF_SPEECH,
                "alpha".equals(word) ? "n." : "");
        values.put(CardFlowDatabaseHelper.COLUMN_MEANING, meaning);
        values.put(CardFlowDatabaseHelper.COLUMN_SOURCE_ORDER, order);
        return helper.getWritableDatabase().insertOrThrow(
                CardFlowDatabaseHelper.TABLE_WORDS, null, values);
    }

    private void insertLearning(CardFlowDatabaseHelper helper, long wordId, boolean mastered,
                                int wrongCount, Long lastWrongAt) {
        ContentValues values = new ContentValues();
        values.put(CardFlowDatabaseHelper.COLUMN_WORD_ID, wordId);
        if (mastered) {
            values.put(CardFlowDatabaseHelper.COLUMN_LEARNED_AT, 1_000L);
            values.put(CardFlowDatabaseHelper.COLUMN_LEARNED_DATE, "2026-12-20");
        }
        values.put(CardFlowDatabaseHelper.COLUMN_WRONG_COUNT, wrongCount);
        if (lastWrongAt != null) {
            values.put(CardFlowDatabaseHelper.COLUMN_LAST_WRONG_AT, lastWrongAt);
        }
        helper.getWritableDatabase().insertOrThrow(
                CardFlowDatabaseHelper.TABLE_WORD_LEARNING, null, values);
    }

    private void insertDaily(CardFlowDatabaseHelper helper, long bookId, LocalDate date,
                             int learnedCount, boolean completed) {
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

    private long queryWrongCount(long bookId, String word) {
        return queryLong("SELECT wrong_count FROM word_learning WHERE word_id=("
                        + "SELECT _id FROM words WHERE book_id=? AND word=?) AND learned_at IS NOT NULL",
                String.valueOf(bookId), word);
    }

    private long queryWrongLast(long bookId, String word) {
        return queryLong("SELECT last_wrong_at FROM word_learning WHERE word_id=("
                        + "SELECT _id FROM words WHERE book_id=? AND word=?) AND learned_at IS NOT NULL",
                String.valueOf(bookId), word);
    }

    private long queryLong(String sql, String... args) {
        CardFlowDatabaseHelper helper = openHelper();
        try (Cursor cursor = helper.getReadableDatabase().rawQuery(sql, args)) {
            if (!cursor.moveToFirst()) {
                throw new IllegalStateException("query returned no row");
            }
            return cursor.getLong(0);
        } finally {
            helper.close();
        }
    }

    private String text(int viewId) {
        return ((TextView) activity.findViewById(viewId)).getText().toString();
    }

    private String snapshotNonWrongState() {
        CardFlowDatabaseHelper helper = openHelper();
        try {
            SQLiteDatabase db = helper.getReadableDatabase();
            StringBuilder state = new StringBuilder();
            appendRows(db, state, "SELECT word_id,learned_at,learned_date FROM word_learning ORDER BY word_id");
            appendRows(db, state, "SELECT _id,book_id,status,initial_count,pending_count,"
                    + "created_at,completed_at FROM learning_rounds ORDER BY _id");
            appendRows(db, state, "SELECT round_id,word_id,pending_order,confirmed,"
                    + "round_wrong_count FROM learning_round_items ORDER BY round_id,word_id");
            appendRows(db, state, "SELECT book_id,study_date,learned_count,completed,"
                    + "goal_at_completion,completed_at FROM daily_book_stats ORDER BY book_id,study_date");
            return state.toString();
        } finally {
            helper.close();
        }
    }

    private String snapshotPreferences() {
        AppPreferences preferences = AppPreferences.from(context);
        return preferences.isOnboardingCompleted()
                + "|" + preferences.getSelectedBookCode()
                + "|" + preferences.getDailyGoal();
    }

    private static void appendRows(SQLiteDatabase db, StringBuilder state, String query) {
        state.append('[').append(query).append(']');
        try (Cursor cursor = db.rawQuery(query, null)) {
            while (cursor.moveToNext()) {
                state.append('(');
                for (int index = 0; index < cursor.getColumnCount(); index++) {
                    state.append(cursor.getString(index)).append(',');
                }
                state.append(')');
            }
        }
        state.append('\n');
    }

    private void waitFor(String message, MainCondition condition) {
        long deadline = SystemClock.elapsedRealtime() + 10_000L;
        while (SystemClock.elapsedRealtime() < deadline) {
            final boolean[] satisfied = {false};
            instrumentation.runOnMainSync(() -> satisfied[0] = condition.check());
            if (satisfied[0]) {
                return;
            }
            SystemClock.sleep(40L);
        }
        fail(message);
    }

    private interface MainCondition {
        boolean check();
    }
}
