package com.example.cardflow;

import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteStatement;

import java.util.ArrayList;
import java.util.List;
import java.util.function.LongSupplier;

public final class PracticeRepository implements AutoCloseable {

    private final CardFlowDatabaseHelper helper;
    private final boolean ownsHelper;
    private final LongSupplier clock;

    public PracticeRepository(Context context) {
        this(new CardFlowDatabaseHelper(context), true, System::currentTimeMillis);
    }

    PracticeRepository(CardFlowDatabaseHelper helper) {
        this(helper, false, System::currentTimeMillis);
    }

    PracticeRepository(CardFlowDatabaseHelper helper, LongSupplier clock) {
        this(helper, false, clock);
    }

    private PracticeRepository(CardFlowDatabaseHelper helper, boolean ownsHelper,
                               LongSupplier clock) {
        if (helper == null || clock == null) {
            throw new IllegalArgumentException("Repository dependencies are required");
        }
        this.helper = helper;
        this.ownsHelper = ownsHelper;
        this.clock = clock;
    }

    public int countWrongReviewCandidates(long bookId) {
        requirePositive(bookId, "bookId");
        String sql = "SELECT COUNT(*) FROM " + CardFlowDatabaseHelper.TABLE_WORD_LEARNING + " wl"
                + " INNER JOIN " + CardFlowDatabaseHelper.TABLE_WORDS + " w ON w."
                + CardFlowDatabaseHelper.COLUMN_ID + " = wl."
                + CardFlowDatabaseHelper.COLUMN_WORD_ID
                + " WHERE w." + CardFlowDatabaseHelper.COLUMN_BOOK_ID + " = ? AND wl."
                + CardFlowDatabaseHelper.COLUMN_LEARNED_AT + " IS NOT NULL AND wl."
                + CardFlowDatabaseHelper.COLUMN_WRONG_COUNT + " > 0";
        try (Cursor cursor = helper.getReadableDatabase().rawQuery(
                sql, new String[]{String.valueOf(bookId)})) {
            return cursor.moveToFirst() ? cursor.getInt(0) : 0;
        }
    }

    public List<WrongReviewCandidate> getWrongReviewCandidates(long bookId, int limit) {
        requirePositive(bookId, "bookId");
        requirePositive(limit, "limit");
        String sql = "SELECT w." + CardFlowDatabaseHelper.COLUMN_ID + ", w."
                + CardFlowDatabaseHelper.COLUMN_WORD + ", w."
                + CardFlowDatabaseHelper.COLUMN_PHONETIC + ", w."
                + CardFlowDatabaseHelper.COLUMN_PART_OF_SPEECH + ", w."
                + CardFlowDatabaseHelper.COLUMN_MEANING + ", w."
                + CardFlowDatabaseHelper.COLUMN_SOURCE_ORDER + ", wl."
                + CardFlowDatabaseHelper.COLUMN_WRONG_COUNT + ", wl."
                + CardFlowDatabaseHelper.COLUMN_LAST_WRONG_AT
                + " FROM " + CardFlowDatabaseHelper.TABLE_WORD_LEARNING + " wl"
                + " INNER JOIN " + CardFlowDatabaseHelper.TABLE_WORDS + " w ON w."
                + CardFlowDatabaseHelper.COLUMN_ID + " = wl."
                + CardFlowDatabaseHelper.COLUMN_WORD_ID
                + " WHERE w." + CardFlowDatabaseHelper.COLUMN_BOOK_ID + " = ? AND wl."
                + CardFlowDatabaseHelper.COLUMN_LEARNED_AT + " IS NOT NULL AND wl."
                + CardFlowDatabaseHelper.COLUMN_WRONG_COUNT + " > 0"
                + " ORDER BY wl." + CardFlowDatabaseHelper.COLUMN_WRONG_COUNT + " DESC, "
                + "CASE WHEN wl." + CardFlowDatabaseHelper.COLUMN_LAST_WRONG_AT
                + " IS NULL THEN 1 ELSE 0 END ASC, wl."
                + CardFlowDatabaseHelper.COLUMN_LAST_WRONG_AT + " DESC, w."
                + CardFlowDatabaseHelper.COLUMN_SOURCE_ORDER + " ASC, w."
                + CardFlowDatabaseHelper.COLUMN_ID + " ASC LIMIT ?";
        List<WrongReviewCandidate> candidates = new ArrayList<>();
        try (Cursor cursor = helper.getReadableDatabase().rawQuery(sql, new String[]{
                String.valueOf(bookId), String.valueOf(limit)})) {
            while (cursor.moveToNext()) {
                Word word = new Word(
                        cursor.getLong(0), cursor.getString(1), cursor.getString(2),
                        cursor.getString(3), cursor.getString(4), cursor.getInt(5));
                Long lastWrongAt = cursor.isNull(7) ? null : cursor.getLong(7);
                candidates.add(new WrongReviewCandidate(
                        word, true, cursor.getInt(6), lastWrongAt));
            }
        }
        return WrongReviewSelector.select(candidates, limit);
    }

    public int countMasteredWords(long bookId) {
        requirePositive(bookId, "bookId");
        String sql = "SELECT COUNT(*) FROM " + CardFlowDatabaseHelper.TABLE_WORD_LEARNING + " wl"
                + " INNER JOIN " + CardFlowDatabaseHelper.TABLE_WORDS + " w ON w."
                + CardFlowDatabaseHelper.COLUMN_ID + " = wl."
                + CardFlowDatabaseHelper.COLUMN_WORD_ID
                + " WHERE w." + CardFlowDatabaseHelper.COLUMN_BOOK_ID + " = ? AND wl."
                + CardFlowDatabaseHelper.COLUMN_LEARNED_AT + " IS NOT NULL";
        try (Cursor cursor = helper.getReadableDatabase().rawQuery(
                sql, new String[]{String.valueOf(bookId)})) {
            return cursor.moveToFirst() ? cursor.getInt(0) : 0;
        }
    }

    public List<WrongReviewCandidate> getSpellingCandidates(long bookId, int limit) {
        requirePositive(bookId, "bookId");
        requirePositive(limit, "limit");
        String sql = "SELECT w." + CardFlowDatabaseHelper.COLUMN_ID + ", w."
                + CardFlowDatabaseHelper.COLUMN_WORD + ", w."
                + CardFlowDatabaseHelper.COLUMN_PHONETIC + ", w."
                + CardFlowDatabaseHelper.COLUMN_PART_OF_SPEECH + ", w."
                + CardFlowDatabaseHelper.COLUMN_MEANING + ", w."
                + CardFlowDatabaseHelper.COLUMN_SOURCE_ORDER + ", wl."
                + CardFlowDatabaseHelper.COLUMN_WRONG_COUNT + ", wl."
                + CardFlowDatabaseHelper.COLUMN_LAST_WRONG_AT
                + " FROM " + CardFlowDatabaseHelper.TABLE_WORD_LEARNING + " wl"
                + " INNER JOIN " + CardFlowDatabaseHelper.TABLE_WORDS + " w ON w."
                + CardFlowDatabaseHelper.COLUMN_ID + " = wl."
                + CardFlowDatabaseHelper.COLUMN_WORD_ID
                + " WHERE w." + CardFlowDatabaseHelper.COLUMN_BOOK_ID + " = ? AND wl."
                + CardFlowDatabaseHelper.COLUMN_LEARNED_AT + " IS NOT NULL"
                + " ORDER BY wl." + CardFlowDatabaseHelper.COLUMN_WRONG_COUNT + " DESC, "
                + "CASE WHEN wl." + CardFlowDatabaseHelper.COLUMN_LAST_WRONG_AT
                + " IS NULL THEN 1 ELSE 0 END ASC, wl."
                + CardFlowDatabaseHelper.COLUMN_LAST_WRONG_AT + " DESC, w."
                + CardFlowDatabaseHelper.COLUMN_SOURCE_ORDER + " ASC, w."
                + CardFlowDatabaseHelper.COLUMN_ID + " ASC LIMIT ?";
        List<WrongReviewCandidate> candidates = new ArrayList<>();
        try (Cursor cursor = helper.getReadableDatabase().rawQuery(sql, new String[]{
                String.valueOf(bookId), String.valueOf(limit)})) {
            while (cursor.moveToNext()) {
                Word word = new Word(
                        cursor.getLong(0), cursor.getString(1), cursor.getString(2),
                        cursor.getString(3), cursor.getString(4), cursor.getInt(5));
                Long lastWrongAt = cursor.isNull(7) ? null : cursor.getLong(7);
                candidates.add(new WrongReviewCandidate(
                        word, true, cursor.getInt(6), lastWrongAt));
            }
        }
        return java.util.Collections.unmodifiableList(candidates);
    }

    public void recordWrongReviewMistake(long wordId) {
        requirePositive(wordId, "wordId");
        SQLiteDatabase db = helper.getWritableDatabase();
        String sql = "UPDATE " + CardFlowDatabaseHelper.TABLE_WORD_LEARNING + " SET "
                + CardFlowDatabaseHelper.COLUMN_WRONG_COUNT + " = "
                + CardFlowDatabaseHelper.COLUMN_WRONG_COUNT + " + 1, "
                + CardFlowDatabaseHelper.COLUMN_LAST_WRONG_AT + " = ? WHERE "
                + CardFlowDatabaseHelper.COLUMN_WORD_ID + " = ? AND "
                + CardFlowDatabaseHelper.COLUMN_LEARNED_AT + " IS NOT NULL";
        try (SQLiteStatement statement = db.compileStatement(sql)) {
            statement.bindLong(1, clock.getAsLong());
            statement.bindLong(2, wordId);
            int updated = statement.executeUpdateDelete();
            if (updated != 1) {
                throw new IllegalStateException("Unable to record practice mistake");
            }
        }
    }

    @Override
    public void close() {
        if (ownsHelper) {
            helper.close();
        }
    }

    private static void requirePositive(long value, String name) {
        if (value <= 0) {
            throw new IllegalArgumentException(name + " must be positive");
        }
    }
}
