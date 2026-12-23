package com.example.cardflow;

public final class WrongReviewCandidate {

    private final Word word;
    private final boolean mastered;
    private final int wrongCount;
    private final Long lastWrongAt;

    public WrongReviewCandidate(Word word, boolean mastered, int wrongCount, Long lastWrongAt) {
        if (word == null || wrongCount < 0) {
            throw new IllegalArgumentException("Invalid wrong review candidate");
        }
        this.word = word;
        this.mastered = mastered;
        this.wrongCount = wrongCount;
        this.lastWrongAt = lastWrongAt;
    }

    public Word getWord() {
        return word;
    }

    public boolean isMastered() {
        return mastered;
    }

    public int getWrongCount() {
        return wrongCount;
    }

    public Long getLastWrongAt() {
        return lastWrongAt;
    }
}
