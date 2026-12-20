package com.example.cardflow;

public final class LearningQueueEntry {

    private final long wordId;
    private final int initialPosition;
    private final int pendingOrder;
    private final boolean confirmed;
    private final int roundWrongCount;

    public LearningQueueEntry(long wordId, int initialPosition, int pendingOrder,
                              boolean confirmed, int roundWrongCount) {
        if (wordId <= 0) {
            throw new IllegalArgumentException("wordId must be positive");
        }
        if (initialPosition < 0 || pendingOrder < 0 || roundWrongCount < 0) {
            throw new IllegalArgumentException("Queue positions and mistake count must not be negative");
        }
        this.wordId = wordId;
        this.initialPosition = initialPosition;
        this.pendingOrder = pendingOrder;
        this.confirmed = confirmed;
        this.roundWrongCount = roundWrongCount;
    }

    public long getWordId() {
        return wordId;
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
}