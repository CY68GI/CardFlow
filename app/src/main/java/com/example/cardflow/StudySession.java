package com.example.cardflow;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public final class StudySession {

    private final long id;
    private final long bookId;
    private final boolean active;
    private final int currentIndex;
    private final int totalCount;
    private final List<Word> words;
    private final List<Rating> ratings;

    public StudySession(long id, long bookId, boolean active, int currentIndex,
                        int totalCount, List<Word> words, List<Rating> ratings) {
        if (words == null || ratings == null || words.size() != ratings.size()) {
            throw new IllegalArgumentException("Session words and ratings must align");
        }
        if (totalCount != words.size() || currentIndex < 0 || currentIndex > totalCount) {
            throw new IllegalArgumentException("Invalid session progress");
        }
        this.id = id;
        this.bookId = bookId;
        this.active = active;
        this.currentIndex = currentIndex;
        this.totalCount = totalCount;
        this.words = Collections.unmodifiableList(new ArrayList<>(words));
        this.ratings = Collections.unmodifiableList(new ArrayList<>(ratings));
    }

    public long getId() {
        return id;
    }

    public long getBookId() {
        return bookId;
    }

    public boolean isActive() {
        return active;
    }

    public int getCurrentIndex() {
        return currentIndex;
    }

    public int getCurrentNumber() {
        return active && currentIndex < totalCount ? currentIndex + 1 : totalCount;
    }

    public int getTotalCount() {
        return totalCount;
    }

    public Word getCurrentWord() {
        if (!active || currentIndex >= words.size()) {
            return null;
        }
        return words.get(currentIndex);
    }

    public List<Word> getWords() {
        return words;
    }

    public Rating getRatingAt(int position) {
        return ratings.get(position);
    }

    public int getUnknownCount() {
        return countRating(Rating.UNKNOWN);
    }

    public int getUnclearCount() {
        return countRating(Rating.UNCLEAR);
    }

    public int getKnownCount() {
        return countRating(Rating.KNOWN);
    }

    public int getWeakCount() {
        return getUnknownCount() + getUnclearCount();
    }

    private int countRating(Rating target) {
        int count = 0;
        for (Rating rating : ratings) {
            if (rating == target) {
                count++;
            }
        }
        return count;
    }
}