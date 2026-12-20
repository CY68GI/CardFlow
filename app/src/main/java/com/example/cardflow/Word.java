package com.example.cardflow;

public final class Word {

    private final long id;
    private final String word;
    private final String phonetic;
    private final String partOfSpeech;
    private final String meaning;
    private final int sourceOrder;

    public Word(long id, String word, String phonetic, String partOfSpeech,
                String meaning, int sourceOrder) {
        this.id = id;
        this.word = word;
        this.phonetic = phonetic;
        this.partOfSpeech = partOfSpeech;
        this.meaning = meaning;
        this.sourceOrder = sourceOrder;
    }

    public long getId() {
        return id;
    }

    public String getWord() {
        return word;
    }

    public String getPhonetic() {
        return phonetic;
    }

    public String getPartOfSpeech() {
        return partOfSpeech;
    }

    public String getMeaning() {
        return meaning;
    }

    public int getSourceOrder() {
        return sourceOrder;
    }
}