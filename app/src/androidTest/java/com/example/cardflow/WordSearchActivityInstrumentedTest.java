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
import android.widget.TextView;

import androidx.test.ext.junit.runners.AndroidJUnit4;
import androidx.test.platform.app.InstrumentationRegistry;

import com.google.android.material.bottomnavigation.BottomNavigationView;
import com.google.android.material.button.MaterialButton;

import org.junit.After;
import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;
import static org.junit.Assert.fail;

@RunWith(AndroidJUnit4.class)
public class WordSearchActivityInstrumentedTest {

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
    public void bottomNavigationProvidesHomeSearchSettingsAndSwitchesWithoutDuplicates() {
        seedTwoBooksWithMinimalWords();
        activity = launchMainActivity();

        final BottomNavigationView navigation = activity.findViewById(R.id.bottom_navigation);
        final View home = activity.findViewById(R.id.home_container);
        final View search = activity.findViewById(R.id.search_container);
        final View settings = activity.findViewById(R.id.settings_container);

        waitFor("home page should become visible", () ->
                home.getVisibility() == View.VISIBLE
                        && navigation.getVisibility() == View.VISIBLE
                        && navigation.getMenu().size() == 5);

        instrumentation.runOnMainSync(() -> {
            assertEquals(R.id.nav_home, navigation.getMenu().getItem(0).getItemId());
            assertEquals(R.id.nav_search, navigation.getMenu().getItem(1).getItemId());
            assertEquals(R.id.nav_statistics, navigation.getMenu().getItem(2).getItemId());
            assertEquals(R.id.nav_practice, navigation.getMenu().getItem(3).getItemId());
            assertEquals(R.id.nav_settings, navigation.getMenu().getItem(4).getItemId());
            assertEquals(R.id.nav_home, navigation.getSelectedItemId());
            assertEquals(View.VISIBLE, home.getVisibility());
            assertEquals(View.GONE, search.getVisibility());
            assertEquals(View.GONE, settings.getVisibility());
        });

        instrumentation.runOnMainSync(() -> navigation.setSelectedItemId(R.id.nav_search));
        instrumentation.waitForIdleSync();
        instrumentation.runOnMainSync(() -> {
            assertEquals(R.id.nav_search, navigation.getSelectedItemId());
            assertEquals(View.GONE, home.getVisibility());
            assertEquals(View.VISIBLE, search.getVisibility());
            assertEquals(View.GONE, settings.getVisibility());
            assertEquals(View.VISIBLE, navigation.getVisibility());
        });

        instrumentation.runOnMainSync(() -> navigation.setSelectedItemId(R.id.nav_settings));
        instrumentation.waitForIdleSync();
        instrumentation.runOnMainSync(() -> {
            assertEquals(View.GONE, home.getVisibility());
            assertEquals(View.GONE, search.getVisibility());
            assertEquals(View.VISIBLE, settings.getVisibility());
        });

        instrumentation.runOnMainSync(() -> navigation.setSelectedItemId(R.id.nav_home));
        instrumentation.waitForIdleSync();
        instrumentation.runOnMainSync(() -> {
            assertEquals(View.VISIBLE, home.getVisibility());
            assertEquals(View.GONE, search.getVisibility());
            assertEquals(View.GONE, settings.getVisibility());
        });
    }

    @Test
    public void searchDisplaysFieldsEmptyStatesChineseAndIgnoresStaleSubmissions() {
        seedSearchResultData();
        activity = launchMainActivity();
        final BottomNavigationView navigation = activity.findViewById(R.id.bottom_navigation);
        waitFor("home page should load", () -> navigation.getMenu().size() == 5
                && activity.findViewById(R.id.home_container).getVisibility() == View.VISIBLE);
        instrumentation.runOnMainSync(() -> navigation.setSelectedItemId(R.id.nav_search));
        instrumentation.waitForIdleSync();

        final EditText input = activity.findViewById(R.id.search_input);
        final MaterialButton submit = activity.findViewById(R.id.search_submit_button);
        final TextView status = activity.findViewById(R.id.search_status_text);
        final ListView list = activity.findViewById(R.id.search_results_list);
        final WordSearchResultAdapter adapter = (WordSearchResultAdapter) list.getAdapter();

        instrumentation.runOnMainSync(() -> {
            input.setText("  ban  ");
            submit.performClick();
        });
        waitFor("three English substring results", () -> adapter.getCount() == 3
                && list.getVisibility() == View.VISIBLE && status.getVisibility() == View.GONE);

        instrumentation.runOnMainSync(() -> {
            assertEquals("ban", adapter.getItem(0).getWord());
            assertEquals("urban", adapter.getItem(1).getWord());
            assertEquals("banana", adapter.getItem(2).getWord());
            assertFalse(adapter.getItem(0).isMastered());
            assertEquals(0, adapter.getItem(0).getWrongCount());
            assertTrue(adapter.getItem(2).isMastered());
            assertEquals(2, adapter.getItem(2).getWrongCount());

            View urbanRow = adapter.getView(1, null, list);
            assertEquals(View.GONE,
                    urbanRow.findViewById(R.id.search_item_phonetic).getVisibility());
            assertEquals(View.GONE,
                    urbanRow.findViewById(R.id.search_item_part_of_speech).getVisibility());
            assertEquals(View.GONE,
                    urbanRow.findViewById(R.id.search_item_wrong_count).getVisibility());
            assertEquals(activity.getString(R.string.search_status_unlearned),
                    ((TextView) urbanRow.findViewById(R.id.search_item_status)).getText().toString());

            View bananaRow = adapter.getView(2, null, list);
            assertEquals(activity.getString(R.string.review_phonetic_format, "/bəˈnɑːnə/"),
                    ((TextView) bananaRow.findViewById(R.id.search_item_phonetic)).getText().toString());
            assertEquals(View.VISIBLE,
                    bananaRow.findViewById(R.id.search_item_part_of_speech).getVisibility());
            assertEquals(activity.getString(R.string.search_status_mastered),
                    ((TextView) bananaRow.findViewById(R.id.search_item_status)).getText().toString());
            assertEquals("答错 2 次",
                    ((TextView) bananaRow.findViewById(R.id.search_item_wrong_count)).getText().toString());
        });

        instrumentation.runOnMainSync(() -> {
            input.setText("   ");
            submit.performClick();
            assertEquals(0, adapter.getCount());
            assertEquals(activity.getString(R.string.search_empty_query), status.getText().toString());
            assertEquals(View.GONE, list.getVisibility());

            input.setText("香蕉");
            submit.performClick();
        });
        waitFor("Chinese meaning search should return banana", () -> adapter.getCount() == 1
                && "banana".equals(adapter.getItem(0).getWord())
                && list.getVisibility() == View.VISIBLE);

        instrumentation.runOnMainSync(() -> {
            input.setText("   ");
            submit.performClick();
            input.setText("ban");
            submit.performClick();
            input.setText("banana");
            submit.performClick();
        });
        long deadline = SystemClock.elapsedRealtime() + 10_000L;
        boolean sawStaleResult = false;
        boolean reachedLatest = false;
        while (SystemClock.elapsedRealtime() < deadline) {
            final int[] count = {-1};
            final String[] firstWord = {null};
            instrumentation.runOnMainSync(() -> {
                count[0] = adapter.getCount();
                firstWord[0] = count[0] > 0 ? adapter.getItem(0).getWord() : null;
            });
            if (count[0] > 0 && !(count[0] == 1 && "banana".equals(firstWord[0]))) {
                sawStaleResult = true;
            }
            if (count[0] == 1 && "banana".equals(firstWord[0])) {
                reachedLatest = true;
                break;
            }
            SystemClock.sleep(10L);
        }
        assertTrue("latest search result was not shown", reachedLatest);
        assertFalse("an earlier search result overwrote the latest submission", sawStaleResult);

        instrumentation.runOnMainSync(() -> {
            input.setText("zzzz-not-found");
            submit.performClick();
        });
        waitFor("no result state", () -> adapter.getCount() == 0
                && status.getVisibility() == View.VISIBLE
                && activity.getString(R.string.search_no_results).contentEquals(status.getText())
                && list.getVisibility() == View.GONE);
    }

    @Test
    public void searchIsReadOnlyAndShowsUpdatedMasteryAfterRequery() throws Exception {
        CardFlowDatabaseHelper seedHelper = openHelper();
        long bookId;
        long abandonId;
        try {
            bookId = insertBook(seedHelper, DailyGoalOptions.BOOK_CET4, "CET4", 0);
            insertBook(seedHelper, DailyGoalOptions.BOOK_CET6, "CET6", 1);
            abandonId = insertWord(seedHelper, bookId, "abandon", "/əˈbændən/",
                    "v.", "放弃；抛弃", 0);
        } finally {
            seedHelper.close();
        }
        String beforeSearch = snapshotLearningState();

        activity = launchMainActivity();
        final BottomNavigationView navigation = activity.findViewById(R.id.bottom_navigation);
        waitFor("home page should load", () -> activity.findViewById(R.id.home_container)
                .getVisibility() == View.VISIBLE);
        instrumentation.runOnMainSync(() -> navigation.setSelectedItemId(R.id.nav_search));
        instrumentation.waitForIdleSync();

        final EditText input = activity.findViewById(R.id.search_input);
        final MaterialButton submit = activity.findViewById(R.id.search_submit_button);
        final ListView list = activity.findViewById(R.id.search_results_list);
        final WordSearchResultAdapter adapter = (WordSearchResultAdapter) list.getAdapter();
        instrumentation.runOnMainSync(() -> {
            input.setText("abandon");
            submit.performClick();
        });
        waitFor("initial unmastered result", () -> adapter.getCount() == 1
                && !adapter.getItem(0).isMastered()
                && adapter.getItem(0).getWrongCount() == 0);
        instrumentation.waitForIdleSync();
        assertEquals("search must not modify any learning table", beforeSearch, snapshotLearningState());

        CardFlowDatabaseHelper updateHelper = openHelper();
        LearningRepository learningRepository = new LearningRepository(updateHelper, () -> 12_345L);
        try {
            LearningRound round = learningRepository.getOrCreateActiveRound(bookId, 10);
            learningRepository.confirmKnown(round.getId(), abandonId, "2026-12-23", 10);
        } finally {
            learningRepository.close();
            updateHelper.close();
        }

        instrumentation.runOnMainSync(submit::performClick);
        waitFor("requery should show the newly mastered status", () -> adapter.getCount() == 1
                && adapter.getItem(0).isMastered());
        instrumentation.runOnMainSync(() -> assertEquals("已掌握",
                ((TextView) adapter.getView(0, null, list)
                        .findViewById(R.id.search_item_status)).getText().toString()));
    }

    private void seedTwoBooksWithMinimalWords() {
        CardFlowDatabaseHelper helper = openHelper();
        try {
            long cet4 = insertBook(helper, DailyGoalOptions.BOOK_CET4, "CET4", 0);
            long cet6 = insertBook(helper, DailyGoalOptions.BOOK_CET6, "CET6", 1);
            insertWord(helper, cet4, "apple", "", "n.", "苹果", 0);
            insertWord(helper, cet6, "ability", "", "n.", "能力", 0);
        } finally {
            helper.close();
        }
    }

    private void seedSearchResultData() {
        CardFlowDatabaseHelper helper = openHelper();
        try {
            long cet4 = insertBook(helper, DailyGoalOptions.BOOK_CET4, "CET4", 0);
            long cet6 = insertBook(helper, DailyGoalOptions.BOOK_CET6, "CET6", 1);
            insertWord(helper, cet4, "urban", "", "", "城市的", 0);
            long banana = insertWord(helper, cet4, "banana", "/bəˈnɑːnə/",
                    "n.", "香蕉", 1);
            insertWord(helper, cet4, "ban", "/bæn/", "v.", "禁止", 2);
            insertWord(helper, cet6, "banish", "/ˈbænɪʃ/", "v.", "驱逐", 0);
            ContentValues learning = new ContentValues();
            learning.put(CardFlowDatabaseHelper.COLUMN_WORD_ID, banana);
            learning.put(CardFlowDatabaseHelper.COLUMN_LEARNED_AT, 1_000L);
            learning.put(CardFlowDatabaseHelper.COLUMN_LEARNED_DATE, "2026-12-23");
            learning.put(CardFlowDatabaseHelper.COLUMN_WRONG_COUNT, 2);
            learning.put(CardFlowDatabaseHelper.COLUMN_LAST_WRONG_AT, 2_000L);
            helper.getWritableDatabase().insertOrThrow(
                    CardFlowDatabaseHelper.TABLE_WORD_LEARNING, null, learning);
        } finally {
            helper.close();
        }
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
                            String phonetic, String partOfSpeech, String meaning, int order) {
        ContentValues values = new ContentValues();
        values.put(CardFlowDatabaseHelper.COLUMN_BOOK_ID, bookId);
        values.put(CardFlowDatabaseHelper.COLUMN_WORD, word);
        values.put(CardFlowDatabaseHelper.COLUMN_NORMALIZED_WORD,
                word.toLowerCase(java.util.Locale.ROOT));
        values.put(CardFlowDatabaseHelper.COLUMN_PHONETIC, phonetic);
        values.put(CardFlowDatabaseHelper.COLUMN_PART_OF_SPEECH, partOfSpeech);
        values.put(CardFlowDatabaseHelper.COLUMN_MEANING, meaning);
        values.put(CardFlowDatabaseHelper.COLUMN_SOURCE_ORDER, order);
        return helper.getWritableDatabase().insertOrThrow(
                CardFlowDatabaseHelper.TABLE_WORDS, null, values);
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
