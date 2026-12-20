package com.example.cardflow;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

public final class StudyQueuePolicy {

    public static final int MAX_WORDS_PER_ROUND = 10;

    private StudyQueuePolicy() {
    }

    public static List<Word> selectWords(List<Word> candidates) {
        return buildPrioritizedQueue(Collections.emptyList(), candidates);
    }

    public static List<Word> buildPrioritizedQueue(
            List<WeakWord> weakWords, List<Word> unseenWords) {
        List<WeakWord> orderedWeak = new ArrayList<>();
        if (weakWords != null) {
            orderedWeak.addAll(weakWords);
        }
        Collections.sort(orderedWeak, Comparator
                .comparingInt(StudyQueuePolicy::weakPriority)
                .thenComparingInt(item -> item.getWord().getSourceOrder())
                .thenComparingLong(item -> item.getWord().getId()));

        List<Word> orderedUnseen = new ArrayList<>();
        if (unseenWords != null) {
            orderedUnseen.addAll(unseenWords);
        }
        Collections.sort(orderedUnseen, Comparator
                .comparingInt(Word::getSourceOrder)
                .thenComparingLong(Word::getId));

        List<Word> selected = new ArrayList<>();
        Set<Long> selectedIds = new HashSet<>();
        Set<String> selectedWords = new HashSet<>();
        for (WeakWord item : orderedWeak) {
            appendIfSpace(selected, selectedIds, selectedWords, item.getWord());
        }
        for (Word word : orderedUnseen) {
            appendIfSpace(selected, selectedIds, selectedWords, word);
        }
        return selected;
    }

    private static int weakPriority(WeakWord item) {
        return item.getStatus() == Rating.UNKNOWN ? 0 : 1;
    }

    private static void appendIfSpace(List<Word> selected, Set<Long> selectedIds,
                                      Set<String> selectedWords, Word word) {
        if (selected.size() >= MAX_WORDS_PER_ROUND) {
            return;
        }
        String key = normalize(word.getWord());
        if (key.isEmpty() || !selectedIds.add(word.getId()) || !selectedWords.add(key)) {
            return;
        }
        selected.add(word);
    }

    private static String normalize(String value) {
        if (value == null) {
            return "";
        }
        return value.replaceAll("\\s+", "").toLowerCase(Locale.ROOT);
    }
}