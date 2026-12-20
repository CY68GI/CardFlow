package com.example.cardflow;

import java.util.Arrays;
import java.util.Collections;
import java.util.List;

public final class DailyGoalOptions {

    public static final int DEFAULT = 10;
    public static final String BOOK_CET4 = "cet4";
    public static final String BOOK_CET6 = "cet6";

    private static final List<Integer> VALUES = Collections.unmodifiableList(
            Arrays.asList(5, 10, 20, 30, 40, 50, 60, 70, 80, 90, 100));

    private DailyGoalOptions() {
    }

    public static List<Integer> values() {
        return VALUES;
    }

    public static boolean isValid(int value) {
        return VALUES.contains(value);
    }

    public static boolean isValidBookCode(String code) {
        return BOOK_CET4.equals(code) || BOOK_CET6.equals(code);
    }
}