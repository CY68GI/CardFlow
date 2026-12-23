package com.example.cardflow;

import org.junit.Test;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

public class SpellingAnswerCheckerTest {

    @Test
    public void normalizeTrimsWhitespaceAndLowercasesWithRootLocale() {
        assertEquals("abandon", SpellingAnswerChecker.normalize("  AbAnDon  "));
        assertEquals("", SpellingAnswerChecker.normalize(null));
        assertEquals("", SpellingAnswerChecker.normalize("   "));
    }

    @Test
    public void isCorrectAcceptsCaseAndEdgeWhitespaceDifferences() {
        assertTrue(SpellingAnswerChecker.isCorrect("  AbAnDon  ", "abandon"));
        assertTrue(SpellingAnswerChecker.isCorrect("ABANDON", "abandon"));
    }

    @Test
    public void isCorrectRejectsWrongLettersInternalSpacesAndBlankInput() {
        assertFalse(SpellingAnswerChecker.isCorrect("abondon", "abandon"));
        assertFalse(SpellingAnswerChecker.isCorrect("aban don", "abandon"));
        assertFalse(SpellingAnswerChecker.isCorrect("   ", "abandon"));
        assertTrue(SpellingAnswerChecker.isBlank("  \t "));
    }

    @Test
    public void emptyExpectedWordNeverMatches() {
        assertFalse(SpellingAnswerChecker.isCorrect("", ""));
        assertFalse(SpellingAnswerChecker.isCorrect("   ", null));
        assertFalse(SpellingAnswerChecker.isCorrect("word", "   "));
    }
}
