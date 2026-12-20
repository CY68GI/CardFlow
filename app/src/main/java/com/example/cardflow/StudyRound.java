package com.example.cardflow;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public final class StudyRound {

    private final List<Word> words;
    private int currentIndex;
    private boolean answerRevealed;
    private int unknownCount;
    private int unclearCount;
    private int knownCount;

    public StudyRound(List<Word> words) {
        if (words == null || words.isEmpty()) {
            throw new IllegalArgumentException("A study round needs at least one word");
        }
        this.words = Collections.unmodifiableList(new ArrayList<>(words));
    }

    public Word getCurrentWord() {
        if (isFinished()) {
            return null;
        }
        return words.get(currentIndex);
    }

    public int getCurrentNumber() {
        if (isFinished()) {
            return words.size();
        }
        return currentIndex + 1;
    }

    public int getTotal() {
        return words.size();
    }

    public boolean isAnswerRevealed() {
        return answerRevealed;
    }

    public void revealAnswer() {
        if (!isFinished()) {
            answerRevealed = true;
        }
    }

    public boolean recordRating(Rating rating) {
        if (rating == null || isFinished() || !answerRevealed) {
            return false;
        }
        switch (rating) {
            case UNKNOWN:
                unknownCount++;
                break;
            case UNCLEAR:
                unclearCount++;
                break;
            case KNOWN:
                knownCount++;
                break;
            default:
                return false;
        }
        currentIndex++;
        answerRevealed = false;
        return true;
    }

    public boolean isFinished() {
        return currentIndex >= words.size();
    }

    public int getUnknownCount() {
        return unknownCount;
    }

    public int getUnclearCount() {
        return unclearCount;
    }

    public int getKnownCount() {
        return knownCount;
    }
}