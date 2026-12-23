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
import android.widget.LinearLayout;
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
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;
import static org.junit.Assert.fail;

@RunWith(AndroidJUnit4.class)
public class LearningStatisticsActivityInstrumentedTest {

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
        if (activity != null) {
            final Activity activityToFinish = activity;
            instrumentation.runOnMainSync(activityToFinish::finish);
            instrumentation.waitForIdleSync();
            activity = null;
        }
        context.deleteDatabase(CardFlowDatabaseHelper.DATABASE_NAME);
        context.getSharedPreferences(AppPreferences.PREFS_NAME, Context.MODE_PRIVATE)
                .edit().clear().commit();
    }

    @Test
    public void fourTabNavigationAndFreshUserZeroStatisticsAreReadOnly() {
        CardFlowDatabaseHelper helper = openHelper();
        try {
            long cet4 = insertBook(helper, DailyGoalOptions.BOOK_CET4, "CET4", 0);
            insertBook(helper, DailyGoalOptions.BOOK_CET6, "CET6", 1);
            insertWord(helper, cet4, "apple", "苹果", 0);
            insertWord(helper, cet4, "ability", "能力", 1);
        } finally {
            helper.close();
        }
        String stateBefore = snapshotLearningState();
        String prefsBefore = snapshotPreferences();

        activity = launchMainActivity();
        final BottomNavigationView navigation = activity.findViewById(R.id.bottom_navigation);
        final View home = activity.findViewById(R.id.home_container);
        final View statistics = activity.findViewById(R.id.statistics_container);
        final View content = activity.findViewById(R.id.statistics_content);
        final TextView status = activity.findViewById(R.id.statistics_status_text);
        final LinearLayout chart = activity.findViewById(R.id.statistics_chart_container);
        waitFor("home page with four tab entries", () -> home.getVisibility() == View.VISIBLE
                && navigation.getMenu().size() == 5);

        instrumentation.runOnMainSync(() -> {
            assertEquals(R.id.nav_home, navigation.getMenu().getItem(0).getItemId());
            assertEquals(R.id.nav_search, navigation.getMenu().getItem(1).getItemId());
            assertEquals(R.id.nav_statistics, navigation.getMenu().getItem(2).getItemId());
            assertEquals(R.id.nav_practice, navigation.getMenu().getItem(3).getItemId());
            assertEquals(R.id.nav_settings, navigation.getMenu().getItem(4).getItemId());
            assertEquals(R.id.nav_home, navigation.getSelectedItemId());
            navigation.setSelectedItemId(R.id.nav_statistics);
        });
        waitFor("fresh statistics should load", () -> statistics.getVisibility() == View.VISIBLE
                && content.getVisibility() == View.VISIBLE && status.getVisibility() == View.GONE
                && chart.getChildCount() == 7);

        instrumentation.runOnMainSync(() -> {
            assertEquals(R.id.nav_statistics, navigation.getSelectedItemId());
            assertEquals(View.VISIBLE, navigation.getVisibility());
            assertEquals("当前词书：CET4", text(R.id.statistics_book_text));
            assertEquals("已掌握 0 / 2", text(R.id.statistics_mastery_text));
            assertEquals("完成 0%", text(R.id.statistics_percent_text));
            assertEquals("累计答错 0 次", text(R.id.statistics_wrong_text));
            assertEquals("累计完成 0 天", text(R.id.statistics_completed_days_text));
            assertEquals("今日已学 0 词", text(R.id.statistics_today_count_text));
            assertEquals("今日未背", text(R.id.statistics_today_status_text));
            assertEquals("连续学习 0 天", text(R.id.statistics_streak_text));
            assertEquals(Arrays.asList("0", "0", "0", "0", "0", "0", "0"),
                    chartCounts(chart));
            navigation.setSelectedItemId(R.id.nav_search);
        });
        instrumentation.waitForIdleSync();
        instrumentation.runOnMainSync(() -> {
            assertEquals(View.VISIBLE, activity.findViewById(R.id.search_container).getVisibility());
            assertEquals(View.GONE, statistics.getVisibility());
            navigation.setSelectedItemId(R.id.nav_home);
        });
        instrumentation.waitForIdleSync();
        assertEquals("statistics page must be read-only", stateBefore, snapshotLearningState());
        assertEquals("statistics page must not change preferences", prefsBefore, snapshotPreferences());
    }

    @Test
    public void statisticsRefreshesAfterStudyAndSwitchesBook() throws Exception {
        final LocalDate today = LocalDate.now();
        final String todayText = today.toString();
        final LocalDate yesterday = today.minusDays(1);

        CardFlowDatabaseHelper helper = openHelper();
        long cet4;
        long cet4Word3;
        try {
            cet4 = insertBook(helper, DailyGoalOptions.BOOK_CET4, "CET4", 0);
            long cet6 = insertBook(helper, DailyGoalOptions.BOOK_CET6, "CET6", 1);
            long word1 = insertWord(helper, cet4, "apple", "苹果", 0);
            long word2 = insertWord(helper, cet4, "ability", "能力", 1);
            cet4Word3 = insertWord(helper, cet4, "able", "能够的", 2);
            insertWord(helper, cet4, "abandon", "放弃", 3);
            insertLearning(helper, word1, yesterday.toString(), 2, 1_000L);
            insertLearning(helper, word2, todayText, 0, null);
            insertDaily(helper, cet4, yesterday, 2, true);
            insertDaily(helper, cet4, today, 1, false);

            long otherWord = insertWord(helper, cet6, "banish", "驱逐", 0);
            insertWord(helper, cet6, "banana", "香蕉", 1);
            insertLearning(helper, otherWord, todayText, 5, 1_500L);
            insertDaily(helper, cet6, today, 10, true);
        } finally {
            helper.close();
        }

        activity = launchMainActivity();
        final BottomNavigationView navigation = activity.findViewById(R.id.bottom_navigation);
        final View statistics = activity.findViewById(R.id.statistics_container);
        final View content = activity.findViewById(R.id.statistics_content);
        final LinearLayout chart = activity.findViewById(R.id.statistics_chart_container);
        waitFor("home page should load", () -> activity.findViewById(R.id.home_container)
                .getVisibility() == View.VISIBLE);
        instrumentation.runOnMainSync(() -> navigation.setSelectedItemId(R.id.nav_statistics));
        waitFor("known CET4 statistics", () -> content.getVisibility() == View.VISIBLE
                && chart.getChildCount() == 7
                && "已掌握 2 / 4".contentEquals(text(R.id.statistics_mastery_text)));

        instrumentation.runOnMainSync(() -> {
            assertEquals(View.VISIBLE, statistics.getVisibility());
            assertEquals("当前词书：CET4", text(R.id.statistics_book_text));
            assertEquals("已掌握 2 / 4", text(R.id.statistics_mastery_text));
            assertEquals("完成 50%", text(R.id.statistics_percent_text));
            assertEquals("累计答错 2 次", text(R.id.statistics_wrong_text));
            assertEquals("累计完成 1 天", text(R.id.statistics_completed_days_text));
            assertEquals("今日已学 1 词", text(R.id.statistics_today_count_text));
            assertEquals("今日未背", text(R.id.statistics_today_status_text));
            assertEquals("连续学习 2 天", text(R.id.statistics_streak_text));
            assertEquals(Arrays.asList("0", "0", "0", "0", "0", "2", "1"),
                    chartCounts(chart));
        });

        CardFlowDatabaseHelper updateHelper = openHelper();
        LearningRepository learningRepository = new LearningRepository(updateHelper, () -> 12_345L);
        try {
            LearningRound round = learningRepository.getOrCreateActiveRound(cet4, 10);
            learningRepository.confirmKnown(round.getId(), cet4Word3, todayText, 10);
        } finally {
            learningRepository.close();
            updateHelper.close();
        }

        instrumentation.runOnMainSync(() -> navigation.setSelectedItemId(R.id.nav_home));
        instrumentation.waitForIdleSync();
        instrumentation.runOnMainSync(() -> navigation.setSelectedItemId(R.id.nav_statistics));
        waitFor("statistics should refresh after learning", () -> content.getVisibility() == View.VISIBLE
                && "已掌握 3 / 4".contentEquals(text(R.id.statistics_mastery_text)));
        instrumentation.runOnMainSync(() -> {
            assertEquals("完成 75%", text(R.id.statistics_percent_text));
            assertEquals("累计答错 2 次", text(R.id.statistics_wrong_text));
            assertEquals("今日已学 2 词", text(R.id.statistics_today_count_text));
            assertEquals("今日未背", text(R.id.statistics_today_status_text));
            assertEquals("连续学习 2 天", text(R.id.statistics_streak_text));
            assertEquals(Arrays.asList("0", "0", "0", "0", "0", "2", "2"),
                    chartCounts(chart));
            navigation.setSelectedItemId(R.id.nav_settings);
        });
        instrumentation.waitForIdleSync();
        final RadioButton cet6Button = activity.findViewById(R.id.settings_cet6);
        instrumentation.runOnMainSync(cet6Button::performClick);
        instrumentation.waitForIdleSync();
        instrumentation.runOnMainSync(() -> navigation.setSelectedItemId(R.id.nav_statistics));
        waitFor("statistics should switch to CET6", () -> content.getVisibility() == View.VISIBLE
                && "当前词书：CET6".contentEquals(text(R.id.statistics_book_text))
                && "已掌握 1 / 2".contentEquals(text(R.id.statistics_mastery_text)));
        instrumentation.runOnMainSync(() -> {
            assertEquals("完成 50%", text(R.id.statistics_percent_text));
            assertEquals("累计答错 5 次", text(R.id.statistics_wrong_text));
            assertEquals("累计完成 1 天", text(R.id.statistics_completed_days_text));
            assertEquals("今日已学 10 词", text(R.id.statistics_today_count_text));
            assertEquals("今日已背", text(R.id.statistics_today_status_text));
            assertEquals("连续学习 2 天", text(R.id.statistics_streak_text));
            assertEquals(Arrays.asList("0", "0", "0", "0", "0", "0", "10"),
                    chartCounts(chart));
        });
    }

    @Test
    public void statisticsLoadFailureShowsRetryAndKeepsBottomNavigationUsable() {
        CardFlowDatabaseHelper helper = openHelper();
        try {
            long cet4 = insertBook(helper, DailyGoalOptions.BOOK_CET4, "CET4", 0);
            insertBook(helper, DailyGoalOptions.BOOK_CET6, "CET6", 1);
            insertWord(helper, cet4, "apple", "苹果", 0);
        } finally {
            helper.close();
        }

        activity = launchMainActivity();
        final BottomNavigationView navigation = activity.findViewById(R.id.bottom_navigation);
        final View home = activity.findViewById(R.id.home_container);
        final View statistics = activity.findViewById(R.id.statistics_container);
        waitFor("home page should load before injecting failure", () ->
                home.getVisibility() == View.VISIBLE);
        CardFlowDatabaseHelper brokenHelper = openHelper();
        try {
            brokenHelper.getWritableDatabase().execSQL("DROP TABLE daily_book_stats");
        } finally {
            brokenHelper.close();
        }

        instrumentation.runOnMainSync(() -> navigation.setSelectedItemId(R.id.nav_statistics));
        waitFor("statistics failure state", () -> statistics.getVisibility() == View.VISIBLE
                && activity.findViewById(R.id.statistics_content).getVisibility() == View.GONE
                && activity.findViewById(R.id.statistics_retry_button).getVisibility() == View.VISIBLE
                && text(R.id.statistics_status_text).contentEquals(
                        activity.getString(R.string.statistics_load_failed)));
        instrumentation.runOnMainSync(() -> {
            assertEquals(View.VISIBLE, navigation.getVisibility());
            assertTrue(activity.findViewById(R.id.statistics_retry_button) instanceof MaterialButton);
            navigation.setSelectedItemId(R.id.nav_home);
        });
        instrumentation.waitForIdleSync();
        instrumentation.runOnMainSync(() -> {
            assertEquals(View.VISIBLE, home.getVisibility());
            assertEquals(View.GONE, statistics.getVisibility());
        });
    }

    private Activity launchMainActivity() {
        Intent intent = new Intent(context, MainActivity.class);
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
        values.put(CardFlowDatabaseHelper.COLUMN_PHONETIC, "");
        values.put(CardFlowDatabaseHelper.COLUMN_PART_OF_SPEECH, "");
        values.put(CardFlowDatabaseHelper.COLUMN_MEANING, meaning);
        values.put(CardFlowDatabaseHelper.COLUMN_SOURCE_ORDER, order);
        return helper.getWritableDatabase().insertOrThrow(
                CardFlowDatabaseHelper.TABLE_WORDS, null, values);
    }

    private void insertLearning(CardFlowDatabaseHelper helper, long wordId, String learnedDate,
                                int wrongCount, Long lastWrongAt) {
        ContentValues values = new ContentValues();
        values.put(CardFlowDatabaseHelper.COLUMN_WORD_ID, wordId);
        values.put(CardFlowDatabaseHelper.COLUMN_LEARNED_AT, 1_000L);
        values.put(CardFlowDatabaseHelper.COLUMN_LEARNED_DATE, learnedDate);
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

    private String text(int viewId) {
        return ((TextView) activity.findViewById(viewId)).getText().toString();
    }

    private static List<String> chartCounts(LinearLayout chart) {
        List<String> counts = new ArrayList<>();
        for (int index = 0; index < chart.getChildCount(); index++) {
            LinearLayout column = (LinearLayout) chart.getChildAt(index);
            counts.add(((TextView) column.getChildAt(0)).getText().toString());
        }
        return counts;
    }

    private String snapshotLearningState() {
        CardFlowDatabaseHelper helper = openHelper();
        try {
            SQLiteDatabase db = helper.getReadableDatabase();
            StringBuilder state = new StringBuilder();
            appendRows(db, state, "SELECT word_id,learned_at,learned_date,wrong_count,"
                    + "last_wrong_at FROM word_learning ORDER BY word_id");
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
