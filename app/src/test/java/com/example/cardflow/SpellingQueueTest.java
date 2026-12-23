package com.example.cardflow;

import org.junit.Test;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

public class SpellingQueueTest {

    @Test
    public void mixedCorrectAndWrongSequenceRemovesOnlyAfterCorrect() {
        Word first = word(1L, "first", 0);
        Word second = word(2L, "second", 1);
        Word third = word(3L, "third", 2);
        MasteryQueue queue = MasteryQueue.fromInitialSelection(Arrays.asList(first, second, third));

        assertTrue(queue.confirmKnown(1L));
        assertEquals(Arrays.asList(2L, 3L), pendingIds(queue));
        assertEquals(0, queue.getAllEntries().get(0).getRoundWrongCount());
        assertEquals(0, WrongCountRules.afterConfirmedKnown(0));

        assertTrue(queue.recordMistake(2L));
        assertEquals(Arrays.asList(3L, 2L), pendingIds(queue));
        assertEquals(1, queue.getAllEntries().get(1).getRoundWrongCount());
        assertEquals(1, WrongCountRules.afterMistake(0));

        assertTrue(queue.confirmKnown(3L));
        assertEquals(Arrays.asList(2L), pendingIds(queue));
        assertFalse(queue.isFinished());

        assertTrue(queue.recordMistake(2L));
        assertEquals(2, queue.getAllEntries().get(1).getRoundWrongCount());
        assertEquals(2, WrongCountRules.afterMistake(1));

        assertTrue(queue.confirmKnown(2L));
        assertTrue(queue.isFinished());
        assertEquals(0, queue.getAllEntries().get(0).getRoundWrongCount());
        assertEquals(2, queue.getAllEntries().get(1).getRoundWrongCount());
        assertEquals(0, queue.getAllEntries().get(2).getRoundWrongCount());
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
