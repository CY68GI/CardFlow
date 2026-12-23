package com.example.cardflow;

import java.util.Locale;

public final class SpellingAnswerChecker {

    private SpellingAnswerChecker() {
    }

    public static String normalize(String raw) {
        return raw == null ? "" : raw.trim().toLowerCase(Locale.ROOT);
    }

    public static boolean isBlank(String raw) {
        return normalize(raw).isEmpty();
    }

    public static boolean isCorrect(String raw, String expectedWord) {
        String expected = normalize(expectedWord);
        return !expected.isEmpty() && normalize(raw).equals(expected);
    }
}
