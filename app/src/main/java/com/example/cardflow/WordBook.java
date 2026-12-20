package com.example.cardflow;

public final class WordBook {

    private final long id;
    private final String code;
    private final String name;
    private final int wordCount;

    public WordBook(long id, String code, String name, int wordCount) {
        this.id = id;
        this.code = code;
        this.name = name;
        this.wordCount = wordCount;
    }

    public long getId() {
        return id;
    }

    public String getCode() {
        return code;
    }

    public String getName() {
        return name;
    }

    public int getWordCount() {
        return wordCount;
    }
}