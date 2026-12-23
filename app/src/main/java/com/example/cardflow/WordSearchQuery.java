package com.example.cardflow;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

public final class WordSearchQuery {

    private final String normalizedText;

    private WordSearchQuery(String normalizedText) {
        this.normalizedText = normalizedText;
    }

    public static WordSearchQuery from(String rawInput) {
        String trimmed = rawInput == null ? "" : rawInput.trim();
        return new WordSearchQuery(trimmed.toLowerCase(Locale.ROOT));
    }

    public boolean isBlank() {
        return normalizedText.isEmpty();
    }

    public String getNormalizedText() {
        return normalizedText;
    }

    public String getContainsPattern() {
        return "%" + escapeLike(normalizedText) + "%";
    }

    public boolean matches(String word, String meaning) {
        if (isBlank()) {
            return false;
        }
        String normalizedWord = safeLower(word);
        String normalizedMeaning = safeLower(meaning);
        return normalizedWord.contains(normalizedText)
                || normalizedMeaning.contains(normalizedText);
    }

    public List<WordSearchItem> sortDistinct(List<WordSearchItem> items) {
        if (items == null || items.isEmpty()) {
            return Collections.emptyList();
        }
        Map<Long, WordSearchItem> unique = new LinkedHashMap<>();
        for (WordSearchItem item : items) {
            if (item == null) {
                throw new IllegalArgumentException("Search results must not contain null");
            }
            unique.putIfAbsent(item.getWordId(), item);
        }
        List<WordSearchItem> sorted = new ArrayList<>(unique.values());
        Collections.sort(sorted, (left, right) -> {
            boolean leftExact = isExactEnglishMatch(left);
            boolean rightExact = isExactEnglishMatch(right);
            if (leftExact != rightExact) {
                return leftExact ? -1 : 1;
            }
            int order = Integer.compare(left.getSourceOrder(), right.getSourceOrder());
            if (order != 0) {
                return order;
            }
            return Long.compare(left.getWordId(), right.getWordId());
        });
        return Collections.unmodifiableList(sorted);
    }

    private boolean isExactEnglishMatch(WordSearchItem item) {
        return safeLower(item.getWord()).equals(normalizedText);
    }

    static String escapeLike(String value) {
        if (value == null || value.isEmpty()) {
            return "";
        }
        StringBuilder escaped = new StringBuilder(value.length() + 4);
        for (int index = 0; index < value.length(); index++) {
            char character = value.charAt(index);
            if (character == '\\' || character == '%' || character == '_') {
                escaped.append('\\');
            }
            escaped.append(character);
        }
        return escaped.toString();
    }

    private static String safeLower(String value) {
        return value == null ? "" : value.toLowerCase(Locale.ROOT);
    }
}
