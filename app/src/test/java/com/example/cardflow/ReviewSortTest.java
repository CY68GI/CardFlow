package com.example.cardflow;

import org.junit.Test;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;

import static org.junit.Assert.assertEquals;

public class ReviewSortTest {

    @Test
    public void wrongCountDescendingHasPriorityOverRecency() {
        List<LearnedWordItem> items = new ArrayList<>(Arrays.asList(
                item(1, 10, 0, null),
                item(2, 20, 1, 900L),
                item(3, 30, 2, 800L),
                item(4, 40, 3, 100L)));

        Collections.sort(items, ReviewSort.INSTANCE);

        assertEquals(Arrays.asList(4L, 3L, 2L, 1L), ids(items));
    }

    @Test
    public void sameWrongCountUsesMostRecentMistakeAndNullLast() {
        List<LearnedWordItem> items = new ArrayList<>(Arrays.asList(
                item(1, 10, 2, 100L),
                item(2, 20, 2, 500L),
                item(3, 30, 2, null),
                item(4, 40, 2, 300L)));

        Collections.sort(items, ReviewSort.INSTANCE);

        assertEquals(Arrays.asList(2L, 4L, 1L, 3L), ids(items));
    }

    @Test
    public void sameWrongCountAndRecencyUsesSourceOrderThenId() {
        List<LearnedWordItem> items = new ArrayList<>(Arrays.asList(
                item(2, 20, 2, 500L),
                item(4, 10, 2, 500L),
                item(1, 10, 2, 500L)));

        Collections.sort(items, ReviewSort.INSTANCE);

        assertEquals(Arrays.asList(1L, 4L, 2L), ids(items));
    }

    private static LearnedWordItem item(long id, int sourceOrder, int wrongCount, Long lastWrongAt) {
        Word word = new Word(id, "word" + id, "", "", "meaning" + id, sourceOrder);
        return new LearnedWordItem(word, wrongCount, lastWrongAt);
    }

    private static List<Long> ids(List<LearnedWordItem> items) {
        List<Long> ids = new ArrayList<>();
        for (LearnedWordItem item : items) {
            ids.add(item.getWord().getId());
        }
        return ids;
    }
}