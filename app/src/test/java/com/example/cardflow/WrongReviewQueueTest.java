package com.example.cardflow;

import org.junit.Test;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

public class WrongReviewQueueTest {

    @Test
    public void queueKeepsInitialOrderAndReadingMeaningDoesNotChangeIt() {
        Word first = word(1L, "first", 0);
        Word second = word(2L, "second", 1);
        MasteryQueue queue = MasteryQueue.fromInitialSelection(Arrays.asList(first, second));

        assertEquals(Arrays.asList(1L, 2L), pendingIds(queue));
        assertEquals("meaning-first", first.getMeaning());
        assertEquals(Arrays.asList(1L, 2L), pendingIds(queue));
        assertEquals(1L, queue.getCurrentEntry().getWordId());
    }

    @Test
    public void forgottenWordMovesToTailAndMustBeRememberedBeforeCompletion() {
        Word first = word(1L, "first", 0);
        Word second = word(2L, "second", 1);
        MasteryQueue queue = MasteryQueue.fromInitialSelection(Arrays.asList(first, second));

        assertTrue(queue.recordMistake(1L));
        assertEquals(Arrays.asList(2L, 1L), pendingIds(queue));
        assertTrue(queue.confirmKnown(2L));
        assertEquals(Arrays.asList(1L), pendingIds(queue));
        assertFalse(queue.isFinished());

        assertTrue(queue.recordMistake(1L));
        assertEquals(Arrays.asList(1L), pendingIds(queue));
        assertTrue(queue.confirmKnown(1L));
        assertTrue(queue.isFinished());
    }

    @Test
    public void rememberedWordDoesNotReturnAndAllDistinctWordsFinishOnce() {
        Word first = word(1L, "first", 0);
        Word second = word(2L, "second", 1);
        Word third = word(3L, "third", 2);
        MasteryQueue queue = MasteryQueue.fromInitialSelection(
                Arrays.asList(first, second, third));

        assertTrue(queue.confirmKnown(1L));
        assertEquals(Arrays.asList(2L, 3L), pendingIds(queue));
        assertFalse(queue.confirmKnown(1L));
        assertTrue(queue.recordMistake(2L));
        assertTrue(queue.confirmKnown(3L));
        assertTrue(queue.confirmKnown(2L));
        assertTrue(queue.isFinished());
        assertEquals(3, queue.getAllEntries().size());
    }

    private static Word word(long id, String text, int sourceOrder) {
        return new Word(id, text, "", "", "meaning-" + text, sourceOrder);
    }

    private static List<Long> pendingIds(MasteryQueue queue) {
        List<Long> ids = new ArrayList<>();
        for (LearningQueueEntry entry : queue.getPendingEntries()) {
            ids.add(entry.getWordId());
        }
        return ids;
    }
}
