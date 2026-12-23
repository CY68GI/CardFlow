package com.example.cardflow;

import android.content.Context;
import android.database.Cursor;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public final class WordSearchRepository implements AutoCloseable {

    private final CardFlowDatabaseHelper helper;
    private final boolean ownsHelper;

    public WordSearchRepository(Context context) {
        this(new CardFlowDatabaseHelper(context), true);
    }

    WordSearchRepository(CardFlowDatabaseHelper helper) {
        this(helper, false);
    }

    private WordSearchRepository(CardFlowDatabaseHelper helper, boolean ownsHelper) {
        if (helper == null) {
            throw new IllegalArgumentException("helper is required");
        }
        this.helper = helper;
        this.ownsHelper = ownsHelper;
    }

    public List<WordSearchItem> search(long bookId, WordSearchQuery query) {
        if (bookId <= 0 || query == null) {
            throw new IllegalArgumentException("bookId and query are required");
        }
        if (query.isBlank()) {
            return Collections.emptyList();
        }

        String sql = "SELECT w." + CardFlowDatabaseHelper.COLUMN_ID + ", w."
                + CardFlowDatabaseHelper.COLUMN_WORD + ", w."
                + CardFlowDatabaseHelper.COLUMN_PHONETIC + ", w."
                + CardFlowDatabaseHelper.COLUMN_PART_OF_SPEECH + ", w."
                + CardFlowDatabaseHelper.COLUMN_MEANING + ", w."
                + CardFlowDatabaseHelper.COLUMN_SOURCE_ORDER + ", "
                + "CASE WHEN wl." + CardFlowDatabaseHelper.COLUMN_LEARNED_AT
                + " IS NOT NULL THEN 1 ELSE 0 END, COALESCE(wl."
                + CardFlowDatabaseHelper.COLUMN_WRONG_COUNT + ", 0)"
                + " FROM " + CardFlowDatabaseHelper.TABLE_WORDS + " w"
                + " LEFT JOIN " + CardFlowDatabaseHelper.TABLE_WORD_LEARNING + " wl ON wl."
                + CardFlowDatabaseHelper.COLUMN_WORD_ID + " = w."
                + CardFlowDatabaseHelper.COLUMN_ID
                + " WHERE w." + CardFlowDatabaseHelper.COLUMN_BOOK_ID + " = ? AND (w."
                + CardFlowDatabaseHelper.COLUMN_NORMALIZED_WORD + " LIKE ? ESCAPE '\\' OR w."
                + CardFlowDatabaseHelper.COLUMN_MEANING + " LIKE ? ESCAPE '\\')";

        String pattern = query.getContainsPattern();
        List<WordSearchItem> results = new ArrayList<>();
        try (Cursor cursor = helper.getReadableDatabase().rawQuery(
                sql, new String[]{String.valueOf(bookId), pattern, pattern})) {
            while (cursor.moveToNext()) {
                results.add(new WordSearchItem(
                        cursor.getLong(0),
                        cursor.getString(1),
                        cursor.getString(2),
                        cursor.getString(3),
                        cursor.getString(4),
                        cursor.getInt(5),
                        cursor.getInt(6) != 0,
                        cursor.getInt(7)));
            }
        }
        return query.sortDistinct(results);
    }

    @Override
    public void close() {
        if (ownsHelper) {
            helper.close();
        }
    }
}
