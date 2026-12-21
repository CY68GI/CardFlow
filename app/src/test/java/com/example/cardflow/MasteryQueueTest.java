package com.example.cardflow;

import org.junit.Test;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

public class MasteryQueueTest {

    @Test
    public void initialSelectionTakesAtMostGoalInSourceOrder() {
        List<Word> candidates = new ArrayList<>();
        for (int i = 1; i <= 15; i++) {
            candidates.add(word(i, (16 - i) * 10));
        }

        List<Word> selected = MasteryQueue.selectInitialWords(candidates, 10);

        assertEquals(10, selected.size());
        assertEquals(15L, selected.get(0).getId());
        assertEquals(6L, selected.get(9).getId());
        for (int i = 1; i < selected.size(); i++) {
            assertTrue(selected.get(i - 1).getSourceOrder() < selected.get(i).getSourceOrder());
        }
    }

    @Test
    public void initialSelectionUsesAllWordsWhenFewerThanGoal() {
        List<Word> candidates = Arrays.asList(
                word(3, 30),
                word(1, 10),
                word(2, 20));

        List<Word> selected = MasteryQueue.selectInitialWords(candidates, 10);

        assertEquals(Arrays.asList(1L, 2L, 3L), ids(selected));
    }

    @Test
    public void initialSelectionDeduplicatesAndHandlesOneHundredWords() {
        List<Word> candidates = new ArrayList<>();
        for (int i = 1; i <= 105; i++) {
            candidates.add(word(i, i * 10));
        }
        for (int i = 1; i <= 10; i++) {
            candidates.add(word(i, i * 10));
        }

        List<Word> selected = MasteryQueue.selectInitialWords(candidates, 100);

        assertEquals(100, selected.size());
        assertEquals(1L, selected.get(0).getId());
        assertEquals(100L, selected.get(99).getId());
        assertEquals(100, new java.util.HashSet<>(ids(selected)).size());
    }

    @Test
    public void initialQueueAssignsSequentialPositionsAndPendingOrders() {
        MasteryQueue queue = queueOf(1, 2, 3);

        assertEquals(Arrays.asList(1L, 2L, 3L), pendingIds(queue));
        assertEquals(3, queue.getNextPendingOrder());
        assertEquals(0, queue.getCurrentEntry().getInitialPosition());
        assertEquals(0, queue.getCurrentEntry().getPendingOrder());
        assertEquals(2, queue.getPendingEntries().get(2).getPendingOrder());
    }

    @Test
    public void confirmKnownRemovesOnlyTheCurrentHead() {
        MasteryQueue queue = queueOf(1, 2, 3);

        assertFalse(queue.confirmKnown(2));
        assertTrue(queue.confirmKnown(1));

        assertEquals(Arrays.asList(2L, 3L), pendingIds(queue));
        assertTrue(queue.getAllEntries().get(0).isConfirmed());
        assertFalse(queue.confirmKnown(1));
        assertEquals(2, queue.getPendingCount());
    }

    @Test
    public void mistakeMovesCurrentToTailUsingNextPendingOrder() {
        MasteryQueue queue = queueOf(1, 2, 3);

        assertTrue(queue.recordMistake(1));

        assertEquals(Arrays.asList(2L, 3L, 1L), pendingIds(queue));
        LearningQueueEntry requeued = queue.getPendingEntries().get(2);
        assertEquals(3, requeued.getPendingOrder());
        assertEquals(1, requeued.getRoundWrongCount());
        assertEquals(0, requeued.getInitialPosition());
        assertEquals(4, queue.getNextPendingOrder());

        assertTrue(queue.recordMistake(2));
        assertEquals(Arrays.asList(3L, 1L, 2L), pendingIds(queue));
        assertEquals(4, queue.getPendingEntries().get(2).getPendingOrder());
        assertEquals(5, queue.getNextPendingOrder());
        assertFalse(queue.recordMistake(1));
    }

    @Test
    public void roundFinishesOnlyAfterEveryRequeuedWordIsConfirmed() {
        MasteryQueue queue = queueOf(1, 2);

        assertTrue(queue.recordMistake(1));
        assertEquals(Arrays.asList(2L, 1L), pendingIds(queue));
        assertTrue(queue.confirmKnown(2));
        assertTrue(queue.confirmKnown(1));

        assertTrue(queue.isFinished());
        assertNull(queue.getCurrentEntry());
        assertEquals(2, queue.getAllEntries().size());
        assertTrue(queue.getAllEntries().get(0).isConfirmed());
        assertTrue(queue.getAllEntries().get(1).isConfirmed());
    }

    @Test
    public void oneHundredWordQueueCanCompleteAfterMistakes() {
        List<Word> words = new ArrayList<>();
        for (int i = 1; i <= 100; i++) {
            words.add(word(i, i));
        }
        MasteryQueue queue = MasteryQueue.fromInitialSelection(words);

        assertTrue(queue.recordMistake(1));
        assertEquals(101, queue.getNextPendingOrder());
        for (int i = 2; i <= 100; i++) {
            assertTrue(queue.confirmKnown(i));
        }
        assertTrue(queue.confirmKnown(1));

        assertTrue(queue.isFinished());
        assertEquals(100, queue.getAllEntries().size());
        assertEquals(101, queue.getNextPendingOrder());
    }

    @Test
    public void repeatedMistakesAccumulateWhileConfirmedKnownLeavesCountUnchanged() {
        MasteryQueue queue = queueOf(1, 2);

        assertTrue(queue.recordMistake(1));
        assertTrue(queue.recordMistake(2));
        assertTrue(queue.recordMistake(1));

        assertEquals(2, findEntry(queue, 1).getRoundWrongCount());
        assertEquals(1, findEntry(queue, 2).getRoundWrongCount());
        assertTrue(queue.confirmKnown(2));
        assertEquals(1, findEntry(queue, 2).getRoundWrongCount());
        assertTrue(queue.confirmKnown(1));
        assertEquals(2, findEntry(queue, 1).getRoundWrongCount());
        assertTrue(queue.isFinished());
    }

    private static LearningQueueEntry findEntry(MasteryQueue queue, long wordId) {
        for (LearningQueueEntry entry : queue.getAllEntries()) {
            if (entry.getWordId() == wordId) {
                return entry;
            }
        }
        throw new AssertionError("Missing queue entry: " + wordId);
    }
    private static MasteryQueue queueOf(long... ids) {
        List<Word> words = new ArrayList<>();
        for (long id : ids) {
            words.add(word(id, (int) id));
        }
        return MasteryQueue.fromInitialSelection(words);
    }

    private static Word word(long id, int sourceOrder) {
        return new Word(id, "word" + id, "", "", "meaning" + id, sourceOrder);
    }

    private static List<Long> ids(List<Word> words) {
        List<Long> ids = new ArrayList<>();
        for (Word word : words) {
            ids.add(word.getId());
        }
        return ids;
    }

    private static List<Long> pendingIds(MasteryQueue queue) {
        List<Long> ids = new ArrayList<>();
        for (LearningQueueEntry entry : queue.getPendingEntries()) {
            ids.add(entry.getWordId());
        }
        return ids;
    }
}