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
import android.widget.EditText;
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

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;
import static org.junit.Assert.fail;

@RunWith(AndroidJUnit4.class)
public class SpellingPracticeActivityInstrumentedTest {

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
    public void practicePageShowsSpellingCountEmptyStateAndReturnsRefresh() {
        CardFlowDatabaseHelper helper = openHelper();
        try {
            long cet4 = insertBook(helper, DailyGoalOptions.BOOK_CET4, "CET4", 0);
            long cet6 = insertBook(helper, DailyGoalOptions.BOOK_CET6, "CET6", 1);
            long a = insertWord(helper, cet4, "alpha", "阿尔法", 0);
            long b = insertWord(helper, cet4, "beta", "贝塔", 1);
            long c = insertWord(helper, cet4, "gamma", "伽马", 2);
            long d = insertWord(helper, cet4, "delta", "德尔塔", 3);
            insertLearning(helper, a, true, 2, 100L);
            insertLearning(helper, b, true, 0, null);
            insertLearning(helper, c, true, 0, null);
            insertLearning(helper, d, false, 5, 400L);
            long e = insertWord(helper, cet6, "echo", "回声", 0);
            insertLearning(helper, e, false, 2, 300L);
        } finally {
            helper.close();
        }

        activity = launchMainActivity();
        final BottomNavigationView navigation = activity.findViewById(R.id.bottom_navigation);
        final View practice = activity.findViewById(R.id.practice_container);
        final TextView wrongCount = activity.findViewById(R.id.practice_wrong_count_text);
        final MaterialButton wrongStart = activity.findViewById(R.id.practice_wrong_start_button);
        final TextView spellingCount = activity.findViewById(R.id.practice_spelling_count_text);
        final MaterialButton spellingStart = activity.findViewById(R.id.practice_spelling_start_button);
        waitFor("home with five bottom entries", () -> activity.findViewById(R.id.home_container)
                .getVisibility() == View.VISIBLE && navigation.getMenu().size() == 5);
        instrumentation.runOnMainSync(() -> navigation.setSelectedItemId(R.id.nav_practice));
        waitFor("practice cards should show both counts", () ->
                practice.getVisibility() == View.VISIBLE
                        && "可复习 1 词".contentEquals(wrongCount.getText())
                        && wrongStart.isEnabled()
                        && "可练习 3 词".contentEquals(spellingCount.getText())
                        && spellingStart.isEnabled());
        instrumentation.runOnMainSync(() -> {
            assertEquals("当前词书：CET4", text(R.id.practice_book_text));
            assertEquals(View.VISIBLE, navigation.getVisibility());
            assertEquals(5, navigation.getMenu().size());
        });

        Instrumentation.ActivityMonitor monitor = instrumentation.addMonitor(
                SpellingPracticeActivity.class.getName(), null, false);
        instrumentation.runOnMainSync(spellingStart::performClick);
        Activity launched = instrumentation.waitForMonitorWithTimeout(monitor, 5_000L);
        instrumentation.removeMonitor(monitor);
        assertNotNull("spelling activity should launch from practice card", launched);
        waitFor("launched spelling activity should show a question", () ->
                launched.findViewById(R.id.spelling_question_container).getVisibility()
                        == View.VISIBLE);
        instrumentation.runOnMainSync(launched::finish);
        instrumentation.waitForIdleSync();
        waitFor("returning should refresh practice counts", () -> practice.getVisibility()
                == View.VISIBLE && "可练习 3 词".contentEquals(spellingCount.getText())
                && spellingStart.isEnabled());

        instrumentation.runOnMainSync(() -> navigation.setSelectedItemId(R.id.nav_settings));
        instrumentation.waitForIdleSync();
        final RadioButton cet6 = activity.findViewById(R.id.settings_cet6);
        instrumentation.runOnMainSync(cet6::performClick);
        instrumentation.waitForIdleSync();
        instrumentation.runOnMainSync(() -> navigation.setSelectedItemId(R.id.nav_practice));
        waitFor("CET6 has no mastered words", () -> practice.getVisibility() == View.VISIBLE
                && "当前词书：CET6".contentEquals(text(R.id.practice_book_text))
                && "暂无错词".contentEquals(wrongCount.getText())
                && "暂无已掌握单词".contentEquals(spellingCount.getText())
                && !spellingStart.isEnabled());
    }

    @Test
    public void spellingHandlesBlankCorrectWrongRetryAndCompletion() {
        CardFlowDatabaseHelper helper = openHelper();
        long bookId;
        try {
            bookId = insertBook(helper, DailyGoalOptions.BOOK_CET4, "CET4", 0);
            insertBook(helper, DailyGoalOptions.BOOK_CET6, "CET6", 1);
            long alpha = insertWord(helper, bookId, "alpha", "阿尔法", 0);
            long beta = insertWord(helper, bookId, "beta", "贝塔", 1);
            long gamma = insertWord(helper, bookId, "gamma", "伽马", 2);
            long delta = insertWord(helper, bookId, "delta", "德尔塔", 3);
            insertLearning(helper, alpha, true, 3, 300L);
            insertLearning(helper, beta, true, 2, 200L);
            insertLearning(helper, gamma, false, 0, null);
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

        activity = launchSpelling(bookId);
        final View question = activity.findViewById(R.id.spelling_question_container);
        final View feedback = activity.findViewById(R.id.spelling_feedback_container);
        final TextView progress = activity.findViewById(R.id.spelling_progress_text);
        final TextView meaning = activity.findViewById(R.id.spelling_meaning_text);
        final TextView partOfSpeech = activity.findViewById(R.id.spelling_part_of_speech_text);
        final TextView errorText = activity.findViewById(R.id.spelling_error_text);
        final EditText input = activity.findViewById(R.id.spelling_input);
        final MaterialButton check = activity.findViewById(R.id.spelling_check_button);
        final TextView feedbackTitle = activity.findViewById(R.id.spelling_feedback_title_text);
        final TextView feedbackWord = activity.findViewById(R.id.spelling_feedback_word_text);
        final TextView feedbackMeaning = activity.findViewById(R.id.spelling_feedback_meaning_text);
        final MaterialButton next = activity.findViewById(R.id.spelling_next_button);
        waitFor("first spelling question", () -> question.getVisibility() == View.VISIBLE
                && "阿尔法".contentEquals(meaning.getText())
                && input.isEnabled() && check.isEnabled());
        instrumentation.runOnMainSync(() -> {
            assertEquals("待拼写 2 / 2 词", progress.getText().toString());
            assertEquals(View.VISIBLE, partOfSpeech.getVisibility());
            assertEquals("n.", partOfSpeech.getText().toString());
            assertEquals(View.GONE, feedback.getVisibility());
            assertEquals("", feedbackWord.getText().toString());

            input.setText("   ");
            check.performClick();
            assertEquals(View.VISIBLE, errorText.getVisibility());
            assertEquals("请输入英文单词", errorText.getText().toString());
            assertEquals("阿尔法", meaning.getText().toString());
        });
        assertEquals(3L, queryWrongCount(bookId, "alpha"));
        assertEquals(300L, queryWrongLast(bookId, "alpha"));

        instrumentation.runOnMainSync(() -> {
            input.setText("  AlPhA  ");
            check.performClick();
            assertEquals(View.GONE, question.getVisibility());
            assertEquals(View.VISIBLE, feedback.getVisibility());
            assertEquals("拼写正确", feedbackTitle.getText().toString());
            assertEquals("alpha", feedbackWord.getText().toString());
            assertEquals("阿尔法", feedbackMeaning.getText().toString());
            assertEquals(View.VISIBLE, feedbackWord.getVisibility());
            next.performClick();
            next.performClick();
        });
        waitFor("beta question after alpha correct", () -> question.getVisibility() == View.VISIBLE
                && "待拼写 1 / 2 词".contentEquals(progress.getText())
                && "贝塔".contentEquals(meaning.getText())
                && input.getText().length() == 0);
        assertEquals(3L, queryWrongCount(bookId, "alpha"));
        assertEquals(300L, queryWrongLast(bookId, "alpha"));

        instrumentation.runOnMainSync(() -> {
            input.setText("betta");
            check.performClick();
            check.performClick();
        });
        waitFor("wrong beta feedback", () -> feedback.getVisibility() == View.VISIBLE
                && "拼写错误，正确答案：beta".contentEquals(feedbackTitle.getText())
                && "贝塔".contentEquals(feedbackMeaning.getText())
                && feedbackWord.getVisibility() == View.GONE);
        assertEquals(3L, queryWrongCount(bookId, "beta"));
        long betaLastWrong = queryWrongLast(bookId, "beta");
        assertTrue(betaLastWrong > 200L);

        instrumentation.runOnMainSync(next::performClick);
        waitFor("beta reappears as a hidden-answer question", () ->
                question.getVisibility() == View.VISIBLE
                        && "贝塔".contentEquals(meaning.getText())
                        && input.getText().length() == 0
                        && View.GONE == feedback.getVisibility());
        instrumentation.runOnMainSync(() -> {
            input.setText("bta");
            check.performClick();
        });
        waitFor("second wrong beta feedback", () -> feedback.getVisibility() == View.VISIBLE
                && "拼写错误，正确答案：beta".contentEquals(feedbackTitle.getText()));
        assertEquals(4L, queryWrongCount(bookId, "beta"));
        long betaLastAfterSecondWrong = queryWrongLast(bookId, "beta");
        assertTrue(betaLastAfterSecondWrong >= betaLastWrong);

        instrumentation.runOnMainSync(next::performClick);
        waitFor("beta question again", () -> question.getVisibility() == View.VISIBLE
                && input.getText().length() == 0);
        instrumentation.runOnMainSync(() -> {
            input.setText("BETA");
            check.performClick();
            assertEquals("拼写正确", feedbackTitle.getText().toString());
            assertEquals("beta", feedbackWord.getText().toString());
            next.performClick();
        });
        waitFor("spelling completion after all correct", () ->
                activity.findViewById(R.id.spelling_complete_container).getVisibility()
                        == View.VISIBLE);
        final ListView completeList = activity.findViewById(R.id.spelling_complete_list);
        final WordSummaryAdapter adapter = (WordSummaryAdapter) completeList.getAdapter();
        instrumentation.runOnMainSync(() -> {
            assertEquals("待拼写 0 / 2 词", progress.getText().toString());
            assertEquals(2, adapter.getCount());
            assertEquals("alpha", adapter.getItem(0).getWord());
            assertEquals("阿尔法", adapter.getItem(0).getMeaning());
            assertEquals("beta", adapter.getItem(1).getWord());
            assertEquals("贝塔", adapter.getItem(1).getMeaning());
            assertEquals(View.VISIBLE,
                    activity.findViewById(R.id.spelling_back_button).getVisibility());
        });
        assertEquals(4L, queryWrongCount(bookId, "beta"));
        assertEquals(betaLastAfterSecondWrong, queryWrongLast(bookId, "beta"));
        assertEquals(nonWrongBefore, snapshotNonWrongState());
        assertEquals(prefsBefore, snapshotPreferences());

        final MaterialButton back = activity.findViewById(R.id.spelling_back_button);
        instrumentation.runOnMainSync(back::performClick);
        instrumentation.waitForIdleSync();
        assertTrue(activity.isFinishing());
        activity = null;
    }

    @Test
    public void rebuiltSpellingActivityStartsFreshRoundAndKeepsSavedMistake() {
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

        activity = launchSpelling(bookId);
        final View question = activity.findViewById(R.id.spelling_question_container);
        final View feedback = activity.findViewById(R.id.spelling_feedback_container);
        final EditText input = activity.findViewById(R.id.spelling_input);
        final MaterialButton check = activity.findViewById(R.id.spelling_check_button);
        final MaterialButton next = activity.findViewById(R.id.spelling_next_button);
        waitFor("alpha question", () -> question.getVisibility() == View.VISIBLE
                && input.isEnabled());
        instrumentation.runOnMainSync(() -> {
            input.setText("alphx");
            check.performClick();
        });
        waitFor("wrong alpha feedback", () -> feedback.getVisibility() == View.VISIBLE);
        assertEquals(4L, queryWrongCount(bookId, "alpha"));
        instrumentation.runOnMainSync(next::performClick);
        waitFor("beta question after alpha requeued", () -> question.getVisibility() == View.VISIBLE
                && "贝塔".contentEquals(((TextView) activity.findViewById(
                        R.id.spelling_meaning_text)).getText()));

        final Activity first = activity;
        instrumentation.runOnMainSync(first::finish);
        instrumentation.waitForIdleSync();
        activity = launchSpelling(bookId);
        waitFor("rebuilt activity restarts from alpha", () ->
                activity.findViewById(R.id.spelling_question_container).getVisibility() == View.VISIBLE
                        && "阿尔法".contentEquals(((TextView) activity.findViewById(
                                R.id.spelling_meaning_text)).getText())
                        && "待拼写 2 / 2 词".contentEquals(((TextView) activity.findViewById(
                                R.id.spelling_progress_text)).getText()));
        instrumentation.runOnMainSync(() -> {
            assertEquals(View.VISIBLE,
                    activity.findViewById(R.id.spelling_question_container).getVisibility());
            assertEquals(View.GONE,
                    activity.findViewById(R.id.spelling_feedback_container).getVisibility());
            assertEquals("", ((EditText) activity.findViewById(R.id.spelling_input))
                    .getText().toString());
            assertEquals(4L, queryWrongCount(bookId, "alpha"));
        });
        assertEquals(nonWrongBefore, snapshotNonWrongState());
        assertEquals(prefsBefore, snapshotPreferences());
    }

    @Test
    public void saveFailurePreservesQuestionInputAndQueueUntilRetrySucceeds() {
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
                    "CREATE TRIGGER fail_spelling_update BEFORE UPDATE OF wrong_count"
                            + " ON word_learning WHEN NEW.word_id = " + alphaId
                            + " BEGIN SELECT RAISE(ABORT, 'forced failure'); END");
        } finally {
            helper.close();
        }

        activity = launchSpelling(bookId);
        final View question = activity.findViewById(R.id.spelling_question_container);
        final View feedback = activity.findViewById(R.id.spelling_feedback_container);
        final TextView errorText = activity.findViewById(R.id.spelling_error_text);
        final TextView progress = activity.findViewById(R.id.spelling_progress_text);
        final EditText input = activity.findViewById(R.id.spelling_input);
        final MaterialButton check = activity.findViewById(R.id.spelling_check_button);
        waitFor("alpha question before failure", () -> question.getVisibility() == View.VISIBLE
                && input.isEnabled());
        instrumentation.runOnMainSync(() -> {
            input.setText("alphx");
            check.performClick();
            check.performClick();
        });
        waitFor("save failure keeps question and input retryable", () ->
                question.getVisibility() == View.VISIBLE
                        && feedback.getVisibility() == View.GONE
                        && errorText.getVisibility() == View.VISIBLE
                        && "保存失败，请重试。".contentEquals(errorText.getText())
                        && input.isEnabled() && check.isEnabled());
        instrumentation.runOnMainSync(() -> {
            assertEquals("alphx", input.getText().toString());
            assertEquals("待拼写 2 / 2 词", progress.getText().toString());
            assertEquals(View.VISIBLE,
                    activity.findViewById(R.id.spelling_meaning_text).getVisibility());
        });
        assertEquals(3L, queryWrongCount(bookId, "alpha"));
        assertEquals(300L, queryWrongLast(bookId, "alpha"));

        CardFlowDatabaseHelper repair = openHelper();
        try {
            repair.getWritableDatabase().execSQL("DROP TRIGGER fail_spelling_update");
        } finally {
            repair.close();
        }
        instrumentation.runOnMainSync(check::performClick);
        waitFor("retry shows wrong feedback", () -> feedback.getVisibility() == View.VISIBLE
                && "拼写错误，正确答案：alpha".contentEquals(
                        ((TextView) activity.findViewById(
                                R.id.spelling_feedback_title_text)).getText()));
        assertEquals(4L, queryWrongCount(bookId, "alpha"));
        assertTrue(queryWrongLast(bookId, "alpha") > 300L);
    }

    @Test
    public void loadFailureShowsRetryAndBackWithoutCrash() {
        CardFlowDatabaseHelper helper = openHelper();
        long bookId;
        try {
            bookId = insertBook(helper, DailyGoalOptions.BOOK_CET4, "CET4", 0);
            insertBook(helper, DailyGoalOptions.BOOK_CET6, "CET6", 1);
            long alpha = insertWord(helper, bookId, "alpha", "阿尔法", 0);
            insertLearning(helper, alpha, true, 2, 100L);
            helper.getWritableDatabase().execSQL("DROP TABLE word_learning");
        } finally {
            helper.close();
        }

        activity = launchSpelling(bookId);
        final TextView status = activity.findViewById(R.id.spelling_status_text);
        final MaterialButton retry = activity.findViewById(R.id.spelling_retry_button);
        final MaterialButton back = activity.findViewById(R.id.spelling_back_button);
        waitFor("spelling load failure state", () ->
                activity.findViewById(R.id.spelling_loading_container).getVisibility() == View.VISIBLE
                        && "加载拼写练习失败，请重试。".contentEquals(status.getText())
                        && retry.getVisibility() == View.VISIBLE
                        && back.getVisibility() == View.VISIBLE);
        instrumentation.runOnMainSync(() -> {
            retry.performClick();
            assertEquals(View.VISIBLE,
                    activity.findViewById(R.id.spelling_loading_container).getVisibility());
        });
        waitFor("retry failure remains recoverable", () -> retry.getVisibility() == View.VISIBLE
                && back.getVisibility() == View.VISIBLE
                && "加载拼写练习失败，请重试。".contentEquals(status.getText()));
        instrumentation.runOnMainSync(back::performClick);
        instrumentation.waitForIdleSync();
        assertTrue(activity.isFinishing());
        activity = null;
    }

    private Activity launchMainActivity() {
        Intent intent = new Intent(context, MainActivity.class);
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
        Activity started = instrumentation.startActivitySync(intent);
        instrumentation.waitForIdleSync();
        return started;
    }

    private Activity launchSpelling(long bookId) {
        Intent intent = new Intent(context, SpellingPracticeActivity.class);
        intent.putExtra(SpellingPracticeActivity.EXTRA_BOOK_ID, bookId);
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
