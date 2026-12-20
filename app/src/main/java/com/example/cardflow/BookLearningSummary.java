package com.example.cardflow;

public final class BookLearningSummary {

    private final long bookId;
    private final int totalCount;
    private final int masteredCount;

    public BookLearningSummary(long bookId, int totalCount, int masteredCount) {
        if (bookId <= 0 || totalCount < 0 || masteredCount < 0 || masteredCount > totalCount) {
            throw new IllegalArgumentException("Invalid learning summary");
        }
        this.bookId = bookId;
        this.totalCount = totalCount;
        this.masteredCount = masteredCount;
    }

    public long getBookId() {
        return bookId;
    }

    public int getTotalCount() {
        return totalCount;
    }

    public int getMasteredCount() {
        return masteredCount;
    }

    public int getRemainingCount() {
        return totalCount - masteredCount;
    }

    public int getUnmasteredCount() {
        return getRemainingCount();
    }

    public boolean isBookFinished() {
        return remainingIsZero();
    }

    private boolean remainingIsZero() {
        return totalCount == masteredCount;
    }
}