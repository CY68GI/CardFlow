package com.example.cardflow;

import org.junit.Test;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

public class StudyQueuePolicyTest {

    @Test
    public void emptyCandidatesReturnEmptyQueue() {
        assertTrue(StudyQueuePolicy.selectWords(null).isEmpty());
        assertTrue(StudyQueuePolicy.selectWords(new ArrayList<>()).isEmpty());
    }

    @Test
    public void fewerThanTenWordsKeepSourceOrder() {
        List<Word> words = Arrays.asList(
                word(10, "zeta", 2),
                word(11, "alpha", 0),
                word(12, "beta", 1));

        List<Word> selected = StudyQueuePolicy.selectWords(words);

        assertEquals(3, selected.size());
        assertEquals("alpha", selected.get(0).getWord());
        assertEquals("beta", selected.get(1).getWord());
        assertEquals("zeta", selected.get(2).getWord());
    }

    @Test
    public void atMostTenDistinctWordsAreSelected() {
        List<Word> words = new ArrayList<>();
        for (int i = 0; i < 11; i++) {
            words.add(word(20 + i, "word" + i, i));
        }
        words.add(word(99, " WORD3 ", 3));

        List<Word> selected = StudyQueuePolicy.selectWords(words);
        Set<String> normalized = new HashSet<>();
        for (Word word : selected) {
            normalized.add(word.getWord().trim().toLowerCase(Locale.ROOT));
        }

        assertEquals(10, selected.size());
        assertEquals(10, normalized.size());
        assertEquals(20, selected.get(0).getId());
        assertEquals(29, selected.get(9).getId());
    }

    private static Word word(long id, String text, int order) {
        return new Word(id, text, "", "", "meaning", order);
    }
}