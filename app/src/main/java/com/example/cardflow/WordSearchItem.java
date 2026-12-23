package com.example.cardflow;

public final class WordSearchItem {

    private final long wordId;
    private final String word;
    private final String phonetic;
    private final String partOfSpeech;
    private final String meaning;
    private final int sourceOrder;
    private final boolean mastered;
    private final int wrongCount;

    public WordSearchItem(long wordId, String word, String phonetic,
                          String partOfSpeech, String meaning, int sourceOrder,
                          boolean mastered, int wrongCount) {
        if (wordId <= 0 || word == null || word.trim().isEmpty() || meaning == null
                || sourceOrder < 0 || wrongCount < 0) {
            throw new IllegalArgumentException("Invalid word search item");
        }
        this.wordId = wordId;
        this.word = word;
        this.phonetic = phonetic == null ? "" : phonetic;
        this.partOfSpeech = partOfSpeech == null ? "" : partOfSpeech;
        this.meaning = meaning;
        this.sourceOrder = sourceOrder;
        this.mastered = mastered;
        this.wrongCount = wrongCount;
    }

    public long getWordId() {
        return wordId;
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

    public boolean isMastered() {
        return mastered;
    }

    public int getWrongCount() {
        return wrongCount;
    }
}
