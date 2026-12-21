package com.example.cardflow;

import java.util.Comparator;
import java.util.Objects;

public final class ReviewSort implements Comparator<LearnedWordItem> {

    public static final ReviewSort INSTANCE = new ReviewSort();

    private ReviewSort() {
    }

    @Override
    public int compare(LearnedWordItem left, LearnedWordItem right) {
        Objects.requireNonNull(left, "left item must not be null");
        Objects.requireNonNull(right, "right item must not be null");

        int result = Integer.compare(right.getWrongCount(), left.getWrongCount());
        if (result != 0) {
            return result;
        }

        Long leftWrongAt = left.getLastWrongAt();
        Long rightWrongAt = right.getLastWrongAt();
        if (leftWrongAt == null && rightWrongAt != null) {
            return 1;
        }
        if (leftWrongAt != null && rightWrongAt == null) {
            return -1;
        }
        if (leftWrongAt != null) {
            result = Long.compare(rightWrongAt, leftWrongAt);
            if (result != 0) {
                return result;
            }
        }

        result = Integer.compare(left.getWord().getSourceOrder(), right.getWord().getSourceOrder());
        if (result != 0) {
            return result;
        }
        return Long.compare(left.getWord().getId(), right.getWord().getId());
    }
}