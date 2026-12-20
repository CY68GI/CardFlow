package com.example.cardflow;

public final class WeakWord {

    private final Word word;
    private final Rating status;

    public WeakWord(Word word, Rating status) {
        if (word == null || status == null
                || (status != Rating.UNKNOWN && status != Rating.UNCLEAR)) {
            throw new IllegalArgumentException("Weak word requires a word and weak status");
        }
        this.word = word;
        this.status = status;
    }

    public Word getWord() {
        return word;
    }

    public Rating getStatus() {
        return status;
    }
}