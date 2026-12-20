package com.example.cardflow;

import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteOpenHelper;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public final class CardFlowDatabaseHelper extends SQLiteOpenHelper {

    public static final String DATABASE_NAME = "cardflow.db";
    public static final int DATABASE_VERSION = 1;

    static final String TABLE_WORD_BOOKS = "word_books";
    static final String TABLE_WORDS = "words";

    static final String COLUMN_ID = "_id";
    static final String COLUMN_CODE = "code";
    static final String COLUMN_NAME = "name";
    static final String COLUMN_SORT_ORDER = "sort_order";
    static final String COLUMN_BOOK_ID = "book_id";
    static final String COLUMN_WORD = "word";
    static final String COLUMN_NORMALIZED_WORD = "normalized_word";
    static final String COLUMN_PHONETIC = "phonetic";
    static final String COLUMN_PART_OF_SPEECH = "part_of_speech";
    static final String COLUMN_MEANING = "meaning";
    static final String COLUMN_SOURCE_ORDER = "source_order";

    private static final String JSON_CODE = "code";
    private static final String JSON_NAME = "name";
    private static final String JSON_WORDS = "words";
    private static final String JSON_WORD = "word";
    private static final String JSON_PHONETIC = "phonetic";
    private static final String JSON_PART_OF_SPEECH = "partOfSpeech";
    private static final String JSON_MEANING = "meaning";
    private static final String JSON_SOURCE_ORDER = "sourceOrder";

    private static final String[] WORD_BOOK_ASSETS = {
            "wordbooks/cet4.json",
            "wordbooks/cet6.json"
    };

    private final Context appContext;

    public CardFlowDatabaseHelper(Context context) {
        super(context, DATABASE_NAME, null, DATABASE_VERSION);
        this.appContext = context.getApplicationContext();
    }

    @Override
    public void onConfigure(SQLiteDatabase db) {
        super.onConfigure(db);
        db.setForeignKeyConstraintsEnabled(true);
    }

    @Override
    public void onCreate(SQLiteDatabase db) {
        db.execSQL("CREATE TABLE " + TABLE_WORD_BOOKS + " ("
                + COLUMN_ID + " INTEGER PRIMARY KEY AUTOINCREMENT, "
                + COLUMN_CODE + " TEXT NOT NULL UNIQUE, "
                + COLUMN_NAME + " TEXT NOT NULL, "
                + COLUMN_SORT_ORDER + " INTEGER NOT NULL)");

        db.execSQL("CREATE TABLE " + TABLE_WORDS + " ("
                + COLUMN_ID + " INTEGER PRIMARY KEY AUTOINCREMENT, "
                + COLUMN_BOOK_ID + " INTEGER NOT NULL, "
                + COLUMN_WORD + " TEXT NOT NULL, "
                + COLUMN_NORMALIZED_WORD + " TEXT NOT NULL, "
                + COLUMN_PHONETIC + " TEXT NOT NULL DEFAULT '', "
                + COLUMN_PART_OF_SPEECH + " TEXT NOT NULL DEFAULT '', "
                + COLUMN_MEANING + " TEXT NOT NULL, "
                + COLUMN_SOURCE_ORDER + " INTEGER NOT NULL, "
                + "FOREIGN KEY (" + COLUMN_BOOK_ID + ") REFERENCES "
                + TABLE_WORD_BOOKS + "(" + COLUMN_ID + ") ON DELETE CASCADE, "
                + "UNIQUE (" + COLUMN_BOOK_ID + ", " + COLUMN_NORMALIZED_WORD + "))");

        db.execSQL("CREATE INDEX idx_words_book_order ON " + TABLE_WORDS
                + " (" + COLUMN_BOOK_ID + ", " + COLUMN_SOURCE_ORDER + ")");

        seedWordBooks(db);
    }

    @Override
    public void onUpgrade(SQLiteDatabase db, int oldVersion, int newVersion) {
        // Version 1 is the initial schema; later plans add their own migrations.
    }

    public List<WordBook> getWordBooks() {
        List<WordBook> books = new ArrayList<>();
        String sql = "SELECT b." + COLUMN_ID + ", b." + COLUMN_CODE + ", b." + COLUMN_NAME
                + ", COUNT(w." + COLUMN_ID + ") AS word_count"
                + " FROM " + TABLE_WORD_BOOKS + " b"
                + " LEFT JOIN " + TABLE_WORDS + " w ON w." + COLUMN_BOOK_ID + " = b." + COLUMN_ID
                + " GROUP BY b." + COLUMN_ID + ", b." + COLUMN_CODE + ", b." + COLUMN_NAME
                + ", b." + COLUMN_SORT_ORDER
                + " ORDER BY b." + COLUMN_SORT_ORDER + " ASC";

        try (Cursor cursor = getReadableDatabase().rawQuery(sql, null)) {
            while (cursor.moveToNext()) {
                books.add(new WordBook(
                        cursor.getLong(0),
                        cursor.getString(1),
                        cursor.getString(2),
                        cursor.getInt(3)));
            }
        }
        return books;
    }

    public List<Word> getWordsForBook(long bookId) {
        List<Word> words = new ArrayList<>();
        String sql = "SELECT " + COLUMN_ID + ", " + COLUMN_WORD + ", " + COLUMN_PHONETIC
                + ", " + COLUMN_PART_OF_SPEECH + ", " + COLUMN_MEANING + ", "
                + COLUMN_SOURCE_ORDER + " FROM " + TABLE_WORDS
                + " WHERE " + COLUMN_BOOK_ID + " = ?"
                + " ORDER BY " + COLUMN_SOURCE_ORDER + " ASC, " + COLUMN_ID + " ASC";
        try (Cursor cursor = getReadableDatabase().rawQuery(
                sql, new String[]{String.valueOf(bookId)})) {
            while (cursor.moveToNext()) {
                words.add(readWord(cursor));
            }
        }
        return words;
    }

    public Word getWordById(long wordId) {
        String sql = "SELECT " + COLUMN_ID + ", " + COLUMN_WORD + ", " + COLUMN_PHONETIC
                + ", " + COLUMN_PART_OF_SPEECH + ", " + COLUMN_MEANING + ", "
                + COLUMN_SOURCE_ORDER + " FROM " + TABLE_WORDS + " WHERE " + COLUMN_ID + " = ?";
        try (Cursor cursor = getReadableDatabase().rawQuery(
                sql, new String[]{String.valueOf(wordId)})) {
            if (cursor.moveToFirst()) {
                return readWord(cursor);
            }
        }
        return null;
    }

    private static Word readWord(Cursor cursor) {
        return new Word(
                cursor.getLong(0),
                cursor.getString(1),
                cursor.getString(2),
                cursor.getString(3),
                cursor.getString(4),
                cursor.getInt(5));
    }
    private void seedWordBooks(SQLiteDatabase db) {
        db.beginTransaction();
        try {
            for (int index = 0; index < WORD_BOOK_ASSETS.length; index++) {
                JSONObject bookJson = readAssetJson(WORD_BOOK_ASSETS[index]);
                String code = bookJson.getString(JSON_CODE);
                String name = bookJson.getString(JSON_NAME);
                JSONArray words = bookJson.getJSONArray(JSON_WORDS);
                if (words.length() == 0) {
                    throw new JSONException("Wordbook has no entries: " + code);
                }

                ContentValues bookValues = new ContentValues();
                bookValues.put(COLUMN_CODE, code);
                bookValues.put(COLUMN_NAME, name);
                bookValues.put(COLUMN_SORT_ORDER, index + 1);
                long bookId = db.insertOrThrow(TABLE_WORD_BOOKS, null, bookValues);

                for (int wordIndex = 0; wordIndex < words.length(); wordIndex++) {
                    JSONObject wordJson = words.getJSONObject(wordIndex);
                    String word = requireString(wordJson, JSON_WORD, false);
                    String normalizedWord = normalizeHeadword(word);
                    if (normalizedWord.isEmpty()) {
                        throw new JSONException("Empty word in " + code);
                    }

                    ContentValues wordValues = new ContentValues();
                    wordValues.put(COLUMN_BOOK_ID, bookId);
                    wordValues.put(COLUMN_WORD, word);
                    wordValues.put(COLUMN_NORMALIZED_WORD, normalizedWord);
                    wordValues.put(COLUMN_PHONETIC, requireString(wordJson, JSON_PHONETIC, true));
                    wordValues.put(COLUMN_PART_OF_SPEECH,
                            requireString(wordJson, JSON_PART_OF_SPEECH, true));
                    wordValues.put(COLUMN_MEANING, requireString(wordJson, JSON_MEANING, false));
                    wordValues.put(COLUMN_SOURCE_ORDER, wordJson.getInt(JSON_SOURCE_ORDER));
                    db.insertOrThrow(TABLE_WORDS, null, wordValues);
                }
            }
            db.setTransactionSuccessful();
        } catch (IOException | JSONException | RuntimeException error) {
            throw new IllegalStateException("Failed to prepare built-in wordbooks", error);
        } finally {
            db.endTransaction();
        }
    }

    private JSONObject readAssetJson(String assetPath) throws IOException, JSONException {
        try (InputStream input = appContext.getAssets().open(assetPath);
             ByteArrayOutputStream output = new ByteArrayOutputStream()) {
            byte[] buffer = new byte[8192];
            int count;
            while ((count = input.read(buffer)) != -1) {
                output.write(buffer, 0, count);
            }
            return new JSONObject(new String(output.toByteArray(), StandardCharsets.UTF_8));
        }
    }

    private static String requireString(JSONObject object, String key, boolean allowEmpty)
            throws JSONException {
        if (!object.has(key)) {
            throw new JSONException("Missing field: " + key);
        }
        String value = object.getString(key).trim();
        if (value.isEmpty() && !allowEmpty) {
            throw new JSONException("Empty required field: " + key);
        }
        return value;
    }

    private static String normalizeHeadword(String word) {
        return word.replaceAll("\\s+", "").toLowerCase(Locale.ROOT);
    }
}