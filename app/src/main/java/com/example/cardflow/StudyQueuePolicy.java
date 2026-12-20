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
        if (candidates == null || candidates.isEmpty()) {
            return Collections.emptyList();
        }

        List<Word> sorted = new ArrayList<>(candidates);
        Collections.sort(sorted, Comparator
                .comparingInt(Word::getSourceOrder)
                .thenComparingLong(Word::getId));

        List<Word> selected = new ArrayList<>();
        Set<String> seen = new HashSet<>();
        for (Word word : sorted) {
            String key = normalize(word.getWord());
            if (key.isEmpty() || !seen.add(key)) {
                continue;
            }
            selected.add(word);
            if (selected.size() == MAX_WORDS_PER_ROUND) {
                break;
            }
        }
        return selected;
    }

    private static String normalize(String value) {
        if (value == null) {
            return "";
        }
        return value.replaceAll("\\s+", "").toLowerCase(Locale.ROOT);
    }
}