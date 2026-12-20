package com.example.cardflow;

import org.junit.Test;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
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
        assertTrue(StudyQueuePolicy.buildPrioritizedQueue(null, null).isEmpty());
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

    @Test
    public void weakWordsComeFirstInStatusAndSourceOrder() {
        List<WeakWord> weak = Arrays.asList(
                weak(4, "unclearLater", 4, Rating.UNCLEAR),
                weak(2, "unknownFirst", 0, Rating.UNKNOWN),
                weak(3, "unclearFirst", 1, Rating.UNCLEAR),
                weak(1, "unknownLater", 2, Rating.UNKNOWN));
        List<Word> unseen = Arrays.asList(
                word(10, "newTwo", 6),
                word(9, "newOne", 5));

        List<Word> selected = StudyQueuePolicy.buildPrioritizedQueue(weak, unseen);

        assertEquals(Arrays.asList(
                        "unknownFirst", "unknownLater", "unclearFirst", "unclearLater",
                        "newOne", "newTwo"),
                wordsToNames(selected));
    }

    @Test
    public void moreThanTenWeakWordsExcludeUnseenWords() {
        List<WeakWord> weak = new ArrayList<>();
        for (int i = 0; i < 6; i++) {
            weak.add(weak(100 + i, "unclear" + i, i, Rating.UNCLEAR));
            weak.add(weak(200 + i, "unknown" + i, 10 + i, Rating.UNKNOWN));
        }
        Collections.reverse(weak);
        List<Word> unseen = Collections.singletonList(word(999, "newWord", 30));

        List<Word> selected = StudyQueuePolicy.buildPrioritizedQueue(weak, unseen);

        assertEquals(10, selected.size());
        for (int i = 0; i < 6; i++) {
            assertEquals("unknown" + i, selected.get(i).getWord());
        }
        for (int i = 0; i < 4; i++) {
            assertEquals("unclear" + i, selected.get(6 + i).getWord());
        }
        assertTrue(selected.stream().noneMatch(word -> word.getId() == 999));
    }

    @Test
    public void weakWordsUnderTenAreFilledByUnseenWords() {
        List<WeakWord> weak = Arrays.asList(
                weak(1, "unknownA", 0, Rating.UNKNOWN),
                weak(4, "unclearB", 3, Rating.UNCLEAR),
                weak(2, "unclearA", 1, Rating.UNCLEAR),
                weak(3, "unknownB", 2, Rating.UNKNOWN));
        List<Word> unseen = new ArrayList<>();
        for (int i = 6; i >= 0; i--) {
            unseen.add(word(20 + i, "new" + i, 10 + i));
        }

        List<Word> selected = StudyQueuePolicy.buildPrioritizedQueue(weak, unseen);

        assertEquals(10, selected.size());
        assertEquals(Arrays.asList(
                        "unknownA", "unknownB", "unclearA", "unclearB",
                        "new0", "new1", "new2", "new3", "new4", "new5"),
                wordsToNames(selected));
    }

    @Test
    public void onlyWeakWordsProduceShortQueue() {
        List<WeakWord> weak = Arrays.asList(
                weak(1, "one", 0, Rating.UNKNOWN),
                weak(2, "two", 1, Rating.UNCLEAR),
                weak(3, "three", 2, Rating.UNKNOWN));

        List<Word> selected = StudyQueuePolicy.buildPrioritizedQueue(
                weak, Collections.emptyList());

        assertEquals(3, selected.size());
        assertEquals(Arrays.asList("one", "three", "two"), wordsToNames(selected));
    }

    @Test
    public void onlyUnseenWordsStillUseSourceOrder() {
        List<Word> unseen = Arrays.asList(
                word(2, "second", 1),
                word(1, "first", 0));

        List<Word> selected = StudyQueuePolicy.buildPrioritizedQueue(
                Collections.emptyList(), unseen);

        assertEquals(Arrays.asList("first", "second"), wordsToNames(selected));
    }

    @Test(expected = IllegalArgumentException.class)
    public void knownStatusCannotEnterWeakQueue() {
        new WeakWord(word(100, "known", 0), Rating.KNOWN);
    }

    @Test
    public void duplicateAcrossWeakAndUnseenAppearsOnlyOnce() {
        List<WeakWord> weak = Collections.singletonList(
                weak(1, "same", 0, Rating.UNKNOWN));
        List<Word> unseen = Arrays.asList(
                word(1, "same", 1),
                word(2, "next", 2));

        List<Word> selected = StudyQueuePolicy.buildPrioritizedQueue(weak, unseen);

        assertEquals(Arrays.asList("same", "next"), wordsToNames(selected));
    }
    private static List<String> wordsToNames(List<Word> words) {
        List<String> names = new ArrayList<>();
        for (Word word : words) {
            names.add(word.getWord());
        }
        return names;
    }

    private static Word word(long id, String text, int order) {
        return new Word(id, text, "", "", "meaning", order);
    }

    private static WeakWord weak(long id, String text, int order, Rating status) {
        return new WeakWord(word(id, text, order), status);
    }
}