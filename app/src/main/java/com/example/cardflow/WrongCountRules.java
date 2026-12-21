package com.example.cardflow;

public final class WrongCountRules {

    private WrongCountRules() {
    }

    public static int afterMistake(int currentWrongCount) {
        requireNonNegative(currentWrongCount);
        return currentWrongCount + 1;
    }

    public static int afterConfirmedKnown(int currentWrongCount) {
        requireNonNegative(currentWrongCount);
        return currentWrongCount;
    }

    private static void requireNonNegative(int value) {
        if (value < 0) {
            throw new IllegalArgumentException("wrong count must not be negative");
        }
    }
}