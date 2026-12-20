package com.example.cardflow;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;

public final class RoundSnapshot {

    private final LearningRound round;
    private final List<LearningRoundItem> items;

    public RoundSnapshot(LearningRound round, List<LearningRoundItem> items) {
        if (round == null || items == null) {
            throw new IllegalArgumentException("Round and items are required");
        }
        this.round = round;
        this.items = Collections.unmodifiableList(new ArrayList<>(items));
    }

    public LearningRound getRound() {
        return round;
    }

    public List<LearningRoundItem> getItems() {
        return items;
    }

    public List<LearningRoundItem> getPendingItems() {
        List<LearningRoundItem> pending = new ArrayList<>();
        for (LearningRoundItem item : items) {
            if (!item.isConfirmed()) {
                pending.add(item);
            }
        }
        Collections.sort(pending, Comparator.comparingInt(LearningRoundItem::getPendingOrder));
        return Collections.unmodifiableList(pending);
    }

    public LearningRoundItem getCurrentItem() {
        List<LearningRoundItem> pending = getPendingItems();
        return pending.isEmpty() ? null : pending.get(0);
    }
}