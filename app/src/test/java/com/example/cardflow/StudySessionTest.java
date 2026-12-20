package com.example.cardflow;

import org.junit.Test;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;

public class StudySessionTest {

    @Test
    public void threeRatingCountsAddUpToTotalForLatestSession() {
        StudySession session = session(Rating.UNKNOWN, Rating.UNCLEAR, Rating.KNOWN);

        assertEquals(3, session.getTotalCount());
        assertEquals(3, session.getUnknownCount() + session.getUnclearCount()
                + session.getKnownCount());
        assertEquals(2, session.getWeakCount());
    }

    @Test
    public void knownRatingRemovesWordFromWeakCounts() {
        StudySession before = session(Rating.UNKNOWN);
        StudySession after = session(Rating.KNOWN);

        assertEquals(1, before.getWeakCount());
        assertEquals(1, before.getUnknownCount());
        assertEquals(0, after.getWeakCount());
        assertEquals(0, after.getUnknownCount());
        assertEquals(1, after.getKnownCount());
    }

    @Test
    public void unclearToUnknownKeepsWordWeakWithUpdatedStatus() {
        StudySession before = session(Rating.UNCLEAR);
        StudySession after = session(Rating.UNKNOWN);

        assertEquals(1, before.getWeakCount());
        assertEquals(1, before.getUnclearCount());
        assertEquals(0, before.getUnknownCount());
        assertEquals(1, after.getWeakCount());
        assertEquals(0, after.getUnclearCount());
        assertEquals(1, after.getUnknownCount());
    }

    @Test
    public void unknownToUnclearKeepsWordWeakWithUpdatedStatus() {
        StudySession before = session(Rating.UNKNOWN);
        StudySession after = session(Rating.UNCLEAR);

        assertEquals(1, before.getWeakCount());
        assertEquals(1, after.getWeakCount());
        assertEquals(0, after.getUnknownCount());
        assertEquals(1, after.getUnclearCount());
    }

    @Test
    public void completedSessionHasNoCurrentWord() {
        StudySession session = new StudySession(
                1L,
                1L,
                false,
                2,
                2,
                java.util.Arrays.asList(word(1), word(2)),
                java.util.Arrays.asList(Rating.KNOWN, Rating.KNOWN));

        assertFalse(session.isActive());
        assertNull(session.getCurrentWord());
        assertEquals(2, session.getKnownCount());
    }

    private static StudySession session(Rating... ratings) {
        java.util.List<Word> words = new java.util.ArrayList<>();
        java.util.List<Rating> values = new java.util.ArrayList<>();
        for (int i = 0; i < ratings.length; i++) {
            words.add(word(i + 1));
            values.add(ratings[i]);
        }
        return new StudySession(1L, 1L, true, 0, ratings.length, words, values);
    }

    private static Word word(long id) {
        return new Word(id, "word" + id, "", "", "meaning", (int) id - 1);
    }
}