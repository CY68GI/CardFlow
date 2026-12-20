package com.example.cardflow;

import org.junit.Test;

import java.util.Arrays;
import java.util.Collections;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

public class StudyRoundTest {

    @Test
    public void ratingBeforeAnswerIsRejected() {
        StudyRound round = new StudyRound(Collections.singletonList(word(1, "apple", 0)));

        assertFalse(round.recordRating(Rating.KNOWN));
        assertEquals(1, round.getCurrentNumber());
        assertEquals(0, round.getUnknownCount() + round.getUnclearCount() + round.getKnownCount());
    }

    @Test
    public void oneAnswerAcceptsOnlyOneRating() {
        StudyRound round = new StudyRound(Arrays.asList(
                word(1, "apple", 0),
                word(2, "book", 1)));

        round.revealAnswer();
        assertTrue(round.recordRating(Rating.UNKNOWN));
        assertFalse(round.recordRating(Rating.KNOWN));
        assertEquals(2, round.getCurrentNumber());
        assertEquals(0, round.getKnownCount());
        assertEquals(1, round.getUnknownCount());
    }

    @Test
    public void countsAddUpToTotalWhenRoundFinishes() {
        StudyRound round = new StudyRound(Arrays.asList(
                word(1, "apple", 0),
                word(2, "book", 1),
                word(3, "cloud", 2)));
        Rating[] ratings = {Rating.UNKNOWN, Rating.UNCLEAR, Rating.KNOWN};

        for (Rating rating : ratings) {
            round.revealAnswer();
            assertTrue(round.recordRating(rating));
        }

        assertTrue(round.isFinished());
        assertNull(round.getCurrentWord());
        assertEquals(3, round.getTotal());
        assertEquals(3,
                round.getUnknownCount() + round.getUnclearCount() + round.getKnownCount());
        assertEquals(1, round.getUnknownCount());
        assertEquals(1, round.getUnclearCount());
        assertEquals(1, round.getKnownCount());
    }

    private static Word word(long id, String text, int order) {
        return new Word(id, text, "", "", "meaning", order);
    }
}