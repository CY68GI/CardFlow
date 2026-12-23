package com.example.cardflow;

import android.content.ContentValues;
import android.content.Context;

import androidx.test.ext.junit.runners.AndroidJUnit4;
import androidx.test.platform.app.InstrumentationRegistry;

import org.junit.After;
import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;

import java.util.Arrays;
import java.util.List;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;
import static org.junit.Assert.fail;

@RunWith(AndroidJUnit4.class)
public class PracticeRepositoryInstrumentedTest {

    private static final String TEST_DATABASE = "cardflow-practice-repository-test.db";

    private Context context;
    private CardFlowDatabaseHelper helper;
    private PracticeRepository repository;
    private long now;
    private int bookOrder;

    @Before
    public void setUp() {
        context = InstrumentationRegistry.getInstrumentation().getTargetContext();
        context.deleteDatabase(TEST_DATABASE);
        helper = new CardFlowDatabaseHelper(context, TEST_DATABASE, false);
        now = 10_000L;
        repository = new PracticeRepository(helper, () -> now);
        bookOrder = 0;
    }

    @After
    public void tearDown() {
        repository.close();
        helper.close();
        context.deleteDatabase(TEST_DATABASE);
    }

    @Test
    public void candidatesFilterMasteredWrongWordsAndRespectOrderAndLimit() {
        long cet4 = insertBook("practice-cet4", "Practice CET4");
        long cet6 = insertBook("practice-cet6", "Practice CET6");

        long w1 = insertWord(cet4, "one", 2);
        long w2 = insertWord(cet4, "two", 4);
        long w3 = insertWord(cet4, "three", 1);
        long w4 = insertWord(cet4, "four", 0);
        long w5 = insertWord(cet4, "five", 3);
        long w6 = insertWord(cet4, "six", 5);
        long w7 = insertWord(cet4, "seven", 0);
        long other = insertWord(cet6, "other", 0);

        insertLearning(w1, true, 5, 100L);
        insertLearning(w2, true, 5, 200L);
        insertLearning(w3, true, 5, 200L);
        insertLearning(w4, true, 2, 500L);
        insertLearning(w5, true, 0, 600L);
        insertLearning(w6, false, 9, 700L);
        insertLearning(w7, true, 5, null);
        insertLearning(other, true, 8, 800L);

        assertEquals(5, repository.countWrongReviewCandidates(cet4));
        assertEquals(1, repository.countWrongReviewCandidates(cet6));
        assertEquals(0, repository.countWrongReviewCandidates(insertBook("practice-empty", "Empty")));

        List<WrongReviewCandidate> limited = repository.getWrongReviewCandidates(cet4, 3);
        assertEquals(3, limited.size());
        assertEquals(Arrays.asList(w3, w2, w1), ids(limited));

        List<WrongReviewCandidate> all = repository.getWrongReviewCandidates(cet4, 10);
        assertEquals(Arrays.asList(w3, w2, w1, w7, w4), ids(all));
        assertEquals("meaning-one", all.get(2).getWord().getMeaning());
        assertEquals("adj.", all.get(0).getWord().getPartOfSpeech());
        assertNull(all.get(3).getLastWrongAt());

        List<WrongReviewCandidate> otherBook = repository.getWrongReviewCandidates(cet6, 5);
        assertEquals(1, otherBook.size());
        assertEquals(other, otherBook.get(0).getWord().getId());
    }

    @Test
    public void recordMistakeUpdatesOnlyExistingMasteredWordWithFixedClock() {
        long book = insertBook("practice-update", "Practice Update");
        long mastered = insertWord(book, "mastered", 0);
        long unmastered = insertWord(book, "unmastered", 1);
        insertLearning(mastered, true, 2, 100L);
        insertLearning(unmastered, false, 4, 150L);

        repository.recordWrongReviewMistake(mastered);

        assertEquals(3, queryLong("SELECT wrong_count FROM word_learning WHERE word_id=?", mastered));
        assertEquals(10_000L, queryLong(
                "SELECT last_wrong_at FROM word_learning WHERE word_id=?", mastered));
        assertEquals(1_000L, queryLong(
                "SELECT learned_at FROM word_learning WHERE word_id=?", mastered));
        assertEquals("2026-12-20", queryString(
                "SELECT learned_date FROM word_learning WHERE word_id=?", mastered));

        try {
            repository.recordWrongReviewMistake(unmastered);
            fail("unmastered word must not be updated");
        } catch (IllegalStateException expected) {
            // Expected: update affects zero rows.
        }
        assertEquals(4, queryLong("SELECT wrong_count FROM word_learning WHERE word_id=?", unmastered));
        assertEquals(150L, queryLong(
                "SELECT last_wrong_at FROM word_learning WHERE word_id=?", unmastered));

        try {
            repository.recordWrongReviewMistake(9_876_543L);
            fail("missing word must not create a record");
        } catch (IllegalStateException expected) {
            // Expected: no matching learning row.
        }
        assertEquals(2, queryLong("SELECT COUNT(*) FROM word_learning"));
    }

    @Test
    public void spellingCandidatesIncludeAllMasteredWordsInPriorityOrderAndIgnoreUnmastered() {
        long cet4 = insertBook("spelling-cet4", "Spelling CET4");
        long cet6 = insertBook("spelling-cet6", "Spelling CET6");
        long empty = insertBook("spelling-empty", "Spelling Empty");

        long w1 = insertWord(cet4, "one", 2);
        long w2 = insertWord(cet4, "two", 4);
        long w3 = insertWord(cet4, "three", 1);
        long w4 = insertWord(cet4, "four", 0);
        long w5 = insertWord(cet4, "five", 3);
        long w6 = insertWord(cet4, "six", 5);
        long w7 = insertWord(cet4, "seven", 0);
        long other = insertWord(cet6, "other", 0);

        insertLearning(w1, true, 5, 100L);
        insertLearning(w2, true, 5, 200L);
        insertLearning(w3, true, 5, 200L);
        insertLearning(w4, true, 2, 500L);
        insertLearning(w5, true, 0, 600L);
        insertLearning(w6, false, 9, 700L);
        insertLearning(w7, true, 5, null);
        insertLearning(other, true, 8, 800L);

        assertEquals(6, repository.countMasteredWords(cet4));
        assertEquals(1, repository.countMasteredWords(cet6));
        assertEquals(0, repository.countMasteredWords(empty));

        List<WrongReviewCandidate> limited = repository.getSpellingCandidates(cet4, 3);
        assertEquals(Arrays.asList(w3, w2, w1), ids(limited));

        List<WrongReviewCandidate> all = repository.getSpellingCandidates(cet4, 10);
        assertEquals(Arrays.asList(w3, w2, w1, w7, w4, w5), ids(all));
        assertEquals(0, all.get(5).getWrongCount());
        assertNull(all.get(3).getLastWrongAt());
        assertTrue(all.stream().noneMatch(candidate -> candidate.getWord().getId() == w6));

        List<WrongReviewCandidate> otherBook = repository.getSpellingCandidates(cet6, 5);
        assertEquals(1, otherBook.size());
        assertEquals(other, otherBook.get(0).getWord().getId());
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
        values.put(CardFlowDatabaseHelper.COLUMN_PHONETIC, "/" + word + "/");
        values.put(CardFlowDatabaseHelper.COLUMN_PART_OF_SPEECH, "adj.");
        values.put(CardFlowDatabaseHelper.COLUMN_MEANING, "meaning-" + word);
        values.put(CardFlowDatabaseHelper.COLUMN_SOURCE_ORDER, sourceOrder);
        return helper.getWritableDatabase().insertOrThrow(
                CardFlowDatabaseHelper.TABLE_WORDS, null, values);
    }

    private void insertLearning(long wordId, boolean mastered, int wrongCount, Long lastWrongAt) {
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

    private static List<Long> ids(List<WrongReviewCandidate> candidates) {
        Long[] ids = new Long[candidates.size()];
        for (int index = 0; index < candidates.size(); index++) {
            ids[index] = candidates.get(index).getWord().getId();
        }
        return Arrays.asList(ids);
    }

    private long queryLong(String sql, long wordId) {
        try (android.database.Cursor cursor = helper.getReadableDatabase().rawQuery(
                sql, new String[]{String.valueOf(wordId)})) {
            if (!cursor.moveToFirst()) {
                throw new IllegalStateException("query returned no row");
            }
            return cursor.getLong(0);
        }
    }

    private long queryLong(String sql) {
        try (android.database.Cursor cursor =
                     helper.getReadableDatabase().rawQuery(sql, null)) {
            if (!cursor.moveToFirst()) {
                throw new IllegalStateException("query returned no row");
            }
            return cursor.getLong(0);
        }
    }

    private String queryString(String sql, long wordId) {
        try (android.database.Cursor cursor = helper.getReadableDatabase().rawQuery(
                sql, new String[]{String.valueOf(wordId)})) {
            if (!cursor.moveToFirst()) {
                throw new IllegalStateException("query returned no row");
            }
            return cursor.getString(0);
        }
    }
}
