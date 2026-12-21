package com.example.cardflow;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

public final class MasteryQueue {

    private final Map<Long, LearningQueueEntry> entriesById;
    private final List<LearningQueueEntry> pending;
    private int nextPendingOrder;

    private MasteryQueue(List<LearningQueueEntry> initialEntries) {
        entriesById = new LinkedHashMap<>();
        pending = new ArrayList<>();
        for (LearningQueueEntry entry : initialEntries) {
            if (entriesById.put(entry.getWordId(), entry) != null) {
                throw new IllegalArgumentException("Duplicate word in initial queue: " + entry.getWordId());
            }
            pending.add(entry);
        }
        nextPendingOrder = initialEntries.size();
    }

    public static List<Word> selectInitialWords(List<Word> candidates, int dailyGoal) {
        if (dailyGoal <= 0) {
            throw new IllegalArgumentException("dailyGoal must be positive");
        }
        if (candidates == null || candidates.isEmpty()) {
            return Collections.emptyList();
        }

        List<Word> sorted = new ArrayList<>(candidates.size());
        for (Word word : candidates) {
            if (word == null) {
                throw new IllegalArgumentException("Candidate words must not contain null");
            }
            sorted.add(word);
        }
        Collections.sort(sorted, Comparator
                .comparingInt(Word::getSourceOrder)
                .thenComparingLong(Word::getId));

        List<Word> selected = new ArrayList<>();
        Set<Long> seenWordIds = new HashSet<>();
        for (Word word : sorted) {
            if (seenWordIds.add(word.getId())) {
                selected.add(word);
                if (selected.size() == dailyGoal) {
                    break;
                }
            }
        }
        return Collections.unmodifiableList(selected);
    }

    public static MasteryQueue fromInitialSelection(List<Word> selectedWords) {
        if (selectedWords == null) {
            throw new IllegalArgumentException("selectedWords must not be null");
        }
        List<LearningQueueEntry> entries = new ArrayList<>();
        Set<Long> seenWordIds = new HashSet<>();
        for (int position = 0; position < selectedWords.size(); position++) {
            Word word = selectedWords.get(position);
            if (word == null) {
                throw new IllegalArgumentException("Selected words must not contain null");
            }
            if (!seenWordIds.add(word.getId())) {
                throw new IllegalArgumentException("Duplicate selected word: " + word.getId());
            }
            entries.add(new LearningQueueEntry(word.getId(), position, position, false, 0));
        }
        return new MasteryQueue(entries);
    }

    public LearningQueueEntry getCurrentEntry() {
        return pending.isEmpty() ? null : pending.get(0);
    }

    public List<LearningQueueEntry> getPendingEntries() {
        return Collections.unmodifiableList(new ArrayList<>(pending));
    }

    public List<LearningQueueEntry> getAllEntries() {
        return Collections.unmodifiableList(new ArrayList<>(entriesById.values()));
    }

    public int getPendingCount() {
        return pending.size();
    }

    public int getNextPendingOrder() {
        return nextPendingOrder;
    }

    public boolean isFinished() {
        return pending.isEmpty();
    }

    public boolean confirmKnown(long wordId) {
        if (!isCurrent(wordId)) {
            return false;
        }
        LearningQueueEntry current = pending.remove(0);
        LearningQueueEntry confirmed = new LearningQueueEntry(
                current.getWordId(),
                current.getInitialPosition(),
                current.getPendingOrder(),
                true,
                WrongCountRules.afterConfirmedKnown(current.getRoundWrongCount()));
        entriesById.put(wordId, confirmed);
        return true;
    }

    public boolean recordMistake(long wordId) {
        if (!isCurrent(wordId)) {
            return false;
        }
        LearningQueueEntry current = pending.remove(0);
        LearningQueueEntry requeued = new LearningQueueEntry(
                current.getWordId(),
                current.getInitialPosition(),
                nextPendingOrder,
                false,
                WrongCountRules.afterMistake(current.getRoundWrongCount()));
        nextPendingOrder++;
        entriesById.put(wordId, requeued);
        pending.add(requeued);
        return true;
    }

    private boolean isCurrent(long wordId) {
        return !pending.isEmpty() && pending.get(0).getWordId() == wordId;
    }
}