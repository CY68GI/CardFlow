package com.example.cardflow;

public final class LearningRoundItem {

    private final Word word;
    private final int initialPosition;
    private final int pendingOrder;
    private final boolean confirmed;
    private final int roundWrongCount;
    private final Long lastAttemptAt;

    public LearningRoundItem(Word word, int initialPosition, int pendingOrder,
                             boolean confirmed, int roundWrongCount, Long lastAttemptAt) {
        if (word == null) {
            throw new IllegalArgumentException("word must not be null");
        }
        if (initialPosition < 0 || pendingOrder < 0 || roundWrongCount < 0) {
            throw new IllegalArgumentException("Invalid round item values");
        }
        this.word = word;
        this.initialPosition = initialPosition;
        this.pendingOrder = pendingOrder;
        this.confirmed = confirmed;
        this.roundWrongCount = roundWrongCount;
        this.lastAttemptAt = lastAttemptAt;
    }

    public Word getWord() {
        return word;
    }

    public long getWordId() {
        return word.getId();
    }

    public int getInitialPosition() {
        return initialPosition;
    }

    public int getPendingOrder() {
        return pendingOrder;
    }

    public boolean isConfirmed() {
        return confirmed;
    }

    public int getRoundWrongCount() {
        return roundWrongCount;
    }

    public Long getLastAttemptAt() {
        return lastAttemptAt;
    }
}