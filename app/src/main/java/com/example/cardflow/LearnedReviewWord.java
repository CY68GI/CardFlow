package com.example.cardflow;

public final class LearnedReviewWord {

    private final Word word;
    private final int wrongCount;
    private final Long lastWrongAt;

    public LearnedReviewWord(Word word, int wrongCount, Long lastWrongAt) {
        if (word == null || wrongCount < 0) {
            throw new IllegalArgumentException("Invalid learned review word");
        }
        this.word = word;
        this.wrongCount = wrongCount;
        this.lastWrongAt = lastWrongAt;
    }

    public Word getWord() {
        return word;
    }

    public int getWrongCount() {
        return wrongCount;
    }

    public Long getLastWrongAt() {
        return lastWrongAt;
    }
}