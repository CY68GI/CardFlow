package com.example.cardflow;

import android.app.Activity;
import android.app.Instrumentation;
import android.content.ContentValues;
import android.content.Context;
import android.content.Intent;
import android.os.SystemClock;
import android.util.Log;
import android.widget.ListView;

import androidx.test.ext.junit.runners.AndroidJUnit4;
import androidx.test.platform.app.InstrumentationRegistry;

import org.junit.Test;
import org.junit.runner.RunWith;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

@RunWith(AndroidJUnit4.class)
public class RoundCompleteListInstrumentedTest {

    @Test
    public void oneHundredWordCompletionListLoadsAndScrollsWithViewRecycling() throws Exception {
        Instrumentation instrumentation = InstrumentationRegistry.getInstrumentation();
        Context context = instrumentation.getTargetContext();
        String databaseName = CardFlowDatabaseHelper.DATABASE_NAME;
        context.deleteDatabase(databaseName);

        long roundId;
        CardFlowDatabaseHelper helper = new CardFlowDatabaseHelper(context, databaseName, false);
        LearningRepository repository = new LearningRepository(helper);
        try {
            long bookId = insertBook(helper, "perf-book", "Performance Book");
            for (int i = 1; i <= 100; i++) {
                insertWord(helper, bookId, String.format("word%03d", i), i);
            }
            LearningRound round = repository.getOrCreateActiveRound(bookId, 100);
            roundId = round.getId();
            for (int i = 0; i < 100; i++) {
                LearningRoundItem current = repository.getRoundSnapshot(roundId).getCurrentItem();
                repository.confirmKnown(roundId, current.getWordId(), "2026-12-21", 100);
            }
            assertTrue(repository.getRoundSnapshot(roundId).getRound().isCompleted());
        } finally {
            repository.close();
            helper.close();
        }

        Activity activity = null;
        try {
            Intent intent = new Intent(context, RoundCompleteActivity.class);
            intent.putExtra(RoundCompleteActivity.EXTRA_ROUND_ID, roundId);
            intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            long startAt = SystemClock.elapsedRealtime();
            activity = instrumentation.startActivitySync(intent);
            final ListView listView = activity.findViewById(R.id.round_complete_list);
            final int[] adapterCount = {0};
            for (int attempt = 0; attempt < 100 && adapterCount[0] != 100; attempt++) {
                SystemClock.sleep(50);
                instrumentation.runOnMainSync(() -> adapterCount[0] = listView.getAdapter().getCount());
            }
            long elapsedMs = SystemClock.elapsedRealtime() - startAt;
            Log.i("RoundCompletePerf", "Loaded 100-word completion list in " + elapsedMs + " ms");
            assertEquals(100, adapterCount[0]);
            assertTrue("Completion list loading was too slow: " + elapsedMs + " ms", elapsedMs < 10_000);

            final RoundCompleteAdapter adapter = (RoundCompleteAdapter) listView.getAdapter();
            instrumentation.runOnMainSync(() -> {
                assertEquals("word001", adapter.getItem(0).getWord().getWord());
                assertEquals("word100", adapter.getItem(99).getWord().getWord());
                assertTrue("ListView should recycle rows instead of inflating 100 at once",
                        listView.getChildCount() < 100);
                listView.setSelection(99);
            });
            instrumentation.waitForIdleSync();

            final int[] lastVisible = {-1};
            final int[] childCount = {0};
            for (int attempt = 0; attempt < 40 && lastVisible[0] != 99; attempt++) {
                instrumentation.runOnMainSync(() -> {
                    lastVisible[0] = listView.getLastVisiblePosition();
                    childCount[0] = listView.getChildCount();
                });
                if (lastVisible[0] != 99) {
                    SystemClock.sleep(50);
                }
            }
            assertEquals(99, lastVisible[0]);
            assertTrue("Scrolled ListView inflated too many children: " + childCount[0],
                    childCount[0] > 0 && childCount[0] < 100);
        } finally {
            if (activity != null) {
                final Activity activityToFinish = activity;
                instrumentation.runOnMainSync(activityToFinish::finish);
                instrumentation.waitForIdleSync();
            }
            context.deleteDatabase(databaseName);
        }
    }

    private static long insertBook(CardFlowDatabaseHelper helper, String code, String name) {
        ContentValues values = new ContentValues();
        values.put(CardFlowDatabaseHelper.COLUMN_CODE, code);
        values.put(CardFlowDatabaseHelper.COLUMN_NAME, name);
        values.put(CardFlowDatabaseHelper.COLUMN_SORT_ORDER, 1);
        return helper.getWritableDatabase().insertOrThrow(
                CardFlowDatabaseHelper.TABLE_WORD_BOOKS, null, values);
    }

    private static long insertWord(CardFlowDatabaseHelper helper, long bookId,
                                   String word, int sourceOrder) {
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
}