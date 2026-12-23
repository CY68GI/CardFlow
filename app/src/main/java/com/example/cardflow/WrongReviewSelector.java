package com.example.cardflow;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public final class WrongReviewSelector {

    private WrongReviewSelector() {
    }

    public static List<WrongReviewCandidate> select(
            List<WrongReviewCandidate> candidates, int limit) {
        if (limit <= 0) {
            throw new IllegalArgumentException("limit must be positive");
        }
        if (candidates == null || candidates.isEmpty()) {
            return Collections.emptyList();
        }
        Map<Long, WrongReviewCandidate> unique = new LinkedHashMap<>();
        for (WrongReviewCandidate candidate : candidates) {
            if (candidate == null) {
                throw new IllegalArgumentException("Candidates must not contain null");
            }
            if (candidate.isMastered() && candidate.getWrongCount() > 0) {
                unique.putIfAbsent(candidate.getWord().getId(), candidate);
            }
        }
        List<WrongReviewCandidate> sorted = new ArrayList<>(unique.values());
        Collections.sort(sorted, (left, right) -> {
            int byWrongCount = Integer.compare(right.getWrongCount(), left.getWrongCount());
            if (byWrongCount != 0) {
                return byWrongCount;
            }
            int byRecentWrong = compareLastWrongAtDesc(left.getLastWrongAt(), right.getLastWrongAt());
            if (byRecentWrong != 0) {
                return byRecentWrong;
            }
            int bySourceOrder = Integer.compare(
                    left.getWord().getSourceOrder(), right.getWord().getSourceOrder());
            if (bySourceOrder != 0) {
                return bySourceOrder;
            }
            return Long.compare(left.getWord().getId(), right.getWord().getId());
        });
        List<WrongReviewCandidate> selected = new ArrayList<>(
                sorted.subList(0, Math.min(limit, sorted.size())));
        return Collections.unmodifiableList(selected);
    }

    private static int compareLastWrongAtDesc(Long left, Long right) {
        if (left == null && right == null) {
            return 0;
        }
        if (left == null) {
            return 1;
        }
        if (right == null) {
            return -1;
        }
        return Long.compare(right, left);
    }
}
