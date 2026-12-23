package com.example.cardflow;

import android.content.ContentValues;
import android.content.Context;

import androidx.test.ext.junit.runners.AndroidJUnit4;
import androidx.test.platform.app.InstrumentationRegistry;

import org.junit.After;
import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;

import java.util.List;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

@RunWith(AndroidJUnit4.class)
public class WordSearchRepositoryInstrumentedTest {

    private static final String TEST_DATABASE = "cardflow-search-repository-test.db";

    private Context context;
    private CardFlowDatabaseHelper helper;
    private WordSearchRepository repository;
    private int bookOrder;

    @Before
    public void setUp() {
        context = InstrumentationRegistry.getInstrumentation().getTargetContext();
        context.deleteDatabase(TEST_DATABASE);
        helper = new CardFlowDatabaseHelper(context, TEST_DATABASE, false);
        repository = new WordSearchRepository(helper);
        bookOrder = 0;
    }

    @After
    public void tearDown() {
        repository.close();
        helper.close();
        context.deleteDatabase(TEST_DATABASE);
    }

    @Test
    public void searchMatchesEnglishAndChineseOnlyInsideSelectedBook() {
        long cet4 = insertBook("search-cet4", "Search CET4");
        long cet6 = insertBook("search-cet6", "Search CET6");
        insertWord(cet4, "abandon", "/əˈbændən/", "v.", "放弃；抛弃", 1);
        insertWord(cet4, "banana", "/bəˈnɑːnə/", "n.", "香蕉", 2);
        insertWord(cet4, "urban", "/ˈɜːbən/", "adj.", "城市的", 3);
        insertWord(cet6, "banish", "/ˈbænɪʃ/", "v.", "驱逐", 1);

        List<WordSearchItem> upperEnglish = repository.search(
                cet4, WordSearchQuery.from("  ABAN  "));
        assertEquals(1, upperEnglish.size());
        assertEquals("abandon", upperEnglish.get(0).getWord());

        List<WordSearchItem> englishSubstring = repository.search(
                cet4, WordSearchQuery.from("BAN"));
        assertEquals(3, englishSubstring.size());
        assertEquals("abandon", englishSubstring.get(0).getWord());
        assertEquals("banana", englishSubstring.get(1).getWord());
        assertEquals("urban", englishSubstring.get(2).getWord());

        List<WordSearchItem> chinese = repository.search(
                cet4, WordSearchQuery.from("香蕉"));
        assertEquals(1, chinese.size());
        assertEquals("banana", chinese.get(0).getWord());

        List<WordSearchItem> otherBook = repository.search(
                cet6, WordSearchQuery.from("ban"));
        assertEquals(1, otherBook.size());
        assertEquals("banish", otherBook.get(0).getWord());

        assertTrue(repository.search(cet4, WordSearchQuery.from("%")).isEmpty());
        assertTrue(repository.search(cet4, WordSearchQuery.from("_")).isEmpty());
        assertTrue(repository.search(cet4, WordSearchQuery.from("   ")).isEmpty());
    }

    @Test
    public void searchRanksExactEnglishFirstAndReturnsLearningState() {
        long bookId = insertBook("search-order", "Search Order");
        long urban = insertWord(bookId, "urban", "/urban/", "adj.", "城市的", 0);
        long banana = insertWord(bookId, "banana", "/banana/", "n.", "香蕉", 1);
        long ban = insertWord(bookId, "ban", "/bæn/", "v.", "禁止", 2);
        insertLearning(banana, true, 2, 5_000L);
        insertLearning(urban, false, 1, 7_000L);

        List<WordSearchItem> results = repository.search(
                bookId, WordSearchQuery.from("ban"));

        assertEquals(3, results.size());
        assertEquals("ban", results.get(0).getWord());
        assertEquals("urban", results.get(1).getWord());
        assertEquals("banana", results.get(2).getWord());
        assertEquals(ban, results.get(0).getWordId());

        WordSearchItem exact = results.get(0);
        assertFalse(exact.isMastered());
        assertEquals(0, exact.getWrongCount());
        assertEquals("禁止", exact.getMeaning());

        WordSearchItem unmasteredWithMistake = results.get(1);
        assertFalse(unmasteredWithMistake.isMastered());
        assertEquals(1, unmasteredWithMistake.getWrongCount());
        assertEquals("adj.", unmasteredWithMistake.getPartOfSpeech());

        WordSearchItem mastered = results.get(2);
        assertTrue(mastered.isMastered());
        assertEquals(2, mastered.getWrongCount());
        assertEquals("/banana/", mastered.getPhonetic());
        assertEquals("香蕉", mastered.getMeaning());
        assertEquals(banana, mastered.getWordId());
    }

    private long insertBook(String code, String name) {
        ContentValues values = new ContentValues();
        values.put(CardFlowDatabaseHelper.COLUMN_CODE, code);
        values.put(CardFlowDatabaseHelper.COLUMN_NAME, name);
        values.put(CardFlowDatabaseHelper.COLUMN_SORT_ORDER, bookOrder++);
        return helper.getWritableDatabase().insertOrThrow(
                CardFlowDatabaseHelper.TABLE_WORD_BOOKS, null, values);
    }

    private long insertWord(long bookId, String word, String phonetic, String partOfSpeech,
                            String meaning, int sourceOrder) {
        ContentValues values = new ContentValues();
        values.put(CardFlowDatabaseHelper.COLUMN_BOOK_ID, bookId);
        values.put(CardFlowDatabaseHelper.COLUMN_WORD, word);
        values.put(CardFlowDatabaseHelper.COLUMN_NORMALIZED_WORD, word.toLowerCase());
        values.put(CardFlowDatabaseHelper.COLUMN_PHONETIC, phonetic);
        values.put(CardFlowDatabaseHelper.COLUMN_PART_OF_SPEECH, partOfSpeech);
        values.put(CardFlowDatabaseHelper.COLUMN_MEANING, meaning);
        values.put(CardFlowDatabaseHelper.COLUMN_SOURCE_ORDER, sourceOrder);
        return helper.getWritableDatabase().insertOrThrow(
                CardFlowDatabaseHelper.TABLE_WORDS, null, values);
    }

    private void insertLearning(long wordId, boolean mastered, int wrongCount, Long lastWrongAt) {
        ContentValues values = new ContentValues();
        values.put(CardFlowDatabaseHelper.COLUMN_WORD_ID, wordId);
        if (mastered) {
            values.put(CardFlowDatabaseHelper.COLUMN_LEARNED_AT, 1_000L);
            values.put(CardFlowDatabaseHelper.COLUMN_LEARNED_DATE, "2026-12-23");
        }
        values.put(CardFlowDatabaseHelper.COLUMN_WRONG_COUNT, wrongCount);
        if (lastWrongAt != null) {
            values.put(CardFlowDatabaseHelper.COLUMN_LAST_WRONG_AT, lastWrongAt);
        }
        helper.getWritableDatabase().insertOrThrow(
                CardFlowDatabaseHelper.TABLE_WORD_LEARNING, null, values);
    }
}
