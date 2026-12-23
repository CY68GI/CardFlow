package com.example.cardflow;

import org.junit.Test;

import java.util.Arrays;
import java.util.List;
import java.util.stream.Collectors;

import static org.junit.Assert.assertEquals;

public class WrongReviewSelectorTest {

    @Test
    public void selectFiltersMasteredWrongWordsSortsAndRemovesDuplicates() {
        WrongReviewCandidate a = candidate(1L, "a", 4, 3, 100L);
        WrongReviewCandidate b = candidate(2L, "b", 2, 3, 200L);
        WrongReviewCandidate c = candidate(3L, "c", 5, 3, 200L);
        WrongReviewCandidate d = candidate(4L, "d", 1, 2, 300L);
        WrongReviewCandidate e = candidate(5L, "e", 0, 3, null);
        WrongReviewCandidate f = candidate(6L, "f", 3, 3, null);
        WrongReviewCandidate unmastered = new WrongReviewCandidate(
                word(7L, "g", 0), false, 9, 999L);
        WrongReviewCandidate zeroWrong = new WrongReviewCandidate(
                word(8L, "h", 0), true, 0, 500L);
        WrongReviewCandidate duplicateB = candidate(2L, "b", 99, 3, 999L);

        List<WrongReviewCandidate> selected = WrongReviewSelector.select(Arrays.asList(
                a, b, c, d, e, f, unmastered, zeroWrong, duplicateB), 10);

        assertEquals(Arrays.asList("b", "c", "a", "e", "f", "d"), words(selected));
        assertEquals(2L, selected.get(0).getWord().getId());
        assertEquals(3, selected.get(0).getWrongCount());
    }

    @Test
    public void selectLimitsWhenDailyGoalIsSmallerOrLargerThanEligibleCount() {
        WrongReviewCandidate a = candidate(1L, "a", 1, 3, 100L);
        WrongReviewCandidate b = candidate(2L, "b", 2, 3, 200L);
        WrongReviewCandidate c = candidate(3L, "c", 0, 3, 300L);

        List<WrongReviewCandidate> limited = WrongReviewSelector.select(
                Arrays.asList(a, b, c), 2);
        assertEquals(Arrays.asList("c", "b"), words(limited));

        List<WrongReviewCandidate> all = WrongReviewSelector.select(
                Arrays.asList(a, b, c), 100);
        assertEquals(Arrays.asList("c", "b", "a"), words(all));
    }

    private static WrongReviewCandidate candidate(long id, String word, int sourceOrder,
                                                  int wrongCount, Long lastWrongAt) {
        return new WrongReviewCandidate(
                word(id, word, sourceOrder), true, wrongCount, lastWrongAt);
    }

    private static Word word(long id, String text, int sourceOrder) {
        return new Word(id, text, "", "", "meaning-" + text, sourceOrder);
    }

    private static List<String> words(List<WrongReviewCandidate> candidates) {
        return candidates.stream()
                .map(candidate -> candidate.getWord().getWord())
                .collect(Collectors.toList());
    }
}
