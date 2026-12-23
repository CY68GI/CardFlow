package com.example.cardflow;

import org.junit.Test;

import java.util.Arrays;
import java.util.List;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

public class WordSearchQueryTest {

    @Test
    public void fromNormalizesWhitespaceAndEnglishCase() {
        WordSearchQuery query = WordSearchQuery.from("  BAN  ");

        assertFalse(query.isBlank());
        assertEquals("ban", query.getNormalizedText());
        assertTrue(WordSearchQuery.from("   ").isBlank());
        assertTrue(WordSearchQuery.from(null).isBlank());
    }

    @Test
    public void patternEscapesLikeWildcardsAndBackslash() {
        WordSearchQuery query = WordSearchQuery.from("100%_a\\b");

        assertEquals("100%_a\\b", query.getNormalizedText());
        assertEquals("%100\\%\\_a\\\\b%", query.getContainsPattern());
        assertEquals("%\\%%", WordSearchQuery.from("%").getContainsPattern());
        assertEquals("%\\_%", WordSearchQuery.from("_").getContainsPattern());
    }

    @Test
    public void matchesEnglishSubstringCaseInsensitivelyAndChineseMeaning() {
        WordSearchQuery english = WordSearchQuery.from("  BAN  ");
        assertTrue(english.matches("banana", "香蕉"));
        assertTrue(english.matches("URBAN", "城市的"));
        assertFalse(english.matches("apple", "苹果"));

        WordSearchQuery chinese = WordSearchQuery.from("香蕉");
        assertTrue(chinese.matches("banana", "香蕉；芭蕉"));
        assertFalse(chinese.matches("apple", "苹果"));
        assertFalse(WordSearchQuery.from("  ").matches("banana", "香蕉"));
    }

    @Test
    public void sortDistinctRanksExactEnglishFirstThenSourceOrderAndRemovesDuplicates() {
        WordSearchQuery query = WordSearchQuery.from("ban");
        WordSearchItem banana = item(11L, "banana", 1, true, 2);
        WordSearchItem urban = item(12L, "urban", 0, false, 0);
        WordSearchItem exactBan = item(13L, "ban", 5, true, 1);
        WordSearchItem duplicateBanana = item(11L, "banana", 99, false, 9);

        List<WordSearchItem> sorted = query.sortDistinct(
                Arrays.asList(banana, urban, exactBan, duplicateBanana));

        assertEquals(3, sorted.size());
        assertEquals("ban", sorted.get(0).getWord());
        assertEquals("urban", sorted.get(1).getWord());
        assertEquals("banana", sorted.get(2).getWord());
        assertEquals(11L, sorted.get(2).getWordId());
        assertTrue(sorted.get(2).isMastered());
        assertEquals(2, sorted.get(2).getWrongCount());
    }

    private static WordSearchItem item(long id, String word, int sourceOrder,
                                       boolean mastered, int wrongCount) {
        return new WordSearchItem(id, word, "", "", "meaning-" + word,
                sourceOrder, mastered, wrongCount);
    }
}
