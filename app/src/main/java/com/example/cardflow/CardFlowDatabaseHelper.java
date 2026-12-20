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
    public static final int DATABASE_VERSION = 3;

    static final String TABLE_WORD_BOOKS = "word_books";
    static final String TABLE_WORDS = "words";
    static final String TABLE_WORD_PROGRESS = "word_progress";
    static final String TABLE_STUDY_SESSIONS = "study_sessions";
    static final String TABLE_STUDY_SESSION_WORDS = "study_session_words";
    static final String TABLE_WORD_LEARNING = "word_learning";
    static final String TABLE_LEARNING_ROUNDS = "learning_rounds";
    static final String TABLE_LEARNING_ROUND_ITEMS = "learning_round_items";
    static final String TABLE_DAILY_BOOK_STATS = "daily_book_stats";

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

    static final String COLUMN_WORD_ID = "word_id";
    static final String COLUMN_STATUS = "status";
    static final String COLUMN_UPDATED_AT = "updated_at";
    static final String COLUMN_CURRENT_INDEX = "current_index";
    static final String COLUMN_TOTAL_COUNT = "total_count";
    static final String COLUMN_CREATED_AT = "created_at";
    static final String COLUMN_COMPLETED_AT = "completed_at";
    static final String COLUMN_SESSION_ID = "session_id";
    static final String COLUMN_POSITION = "position";
    static final String COLUMN_RATING = "rating";

    static final String COLUMN_LEARNED_AT = "learned_at";
    static final String COLUMN_LEARNED_DATE = "learned_date";
    static final String COLUMN_WRONG_COUNT = "wrong_count";
    static final String COLUMN_LAST_WRONG_AT = "last_wrong_at";
    static final String COLUMN_INITIAL_COUNT = "initial_count";
    static final String COLUMN_PENDING_COUNT = "pending_count";
    static final String COLUMN_ROUND_ID = "round_id";
    static final String COLUMN_INITIAL_POSITION = "initial_position";
    static final String COLUMN_PENDING_ORDER = "pending_order";
    static final String COLUMN_CONFIRMED = "confirmed";
    static final String COLUMN_ROUND_WRONG_COUNT = "round_wrong_count";
    static final String COLUMN_LAST_ATTEMPT_AT = "last_attempt_at";
    static final String COLUMN_STUDY_DATE = "study_date";
    static final String COLUMN_LEARNED_COUNT = "learned_count";
    static final String COLUMN_COMPLETED = "completed";
    static final String COLUMN_GOAL_AT_COMPLETION = "goal_at_completion";

    static final String STATUS_ACTIVE = "ACTIVE";
    static final String STATUS_COMPLETED = "COMPLETED";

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
    private final boolean shouldSeedBuiltInWordBooks;

    public CardFlowDatabaseHelper(Context context) {
        this(context, DATABASE_NAME, true);
    }

    CardFlowDatabaseHelper(Context context, String databaseName, boolean seedBuiltInWordBooks) {
        super(context, databaseName, null, DATABASE_VERSION);
        this.appContext = context.getApplicationContext();
        this.shouldSeedBuiltInWordBooks = seedBuiltInWordBooks;
    }

    @Override
    public void onConfigure(SQLiteDatabase db) {
        super.onConfigure(db);
        db.setForeignKeyConstraintsEnabled(true);
    }

    @Override
    public void onCreate(SQLiteDatabase db) {
        createWordbookSchema(db);
        createProgressSchema(db);
        createLearningSchema(db);
        if (shouldSeedBuiltInWordBooks) {
            seedWordBooks(db);
        }
    }

    @Override
    public void onUpgrade(SQLiteDatabase db, int oldVersion, int newVersion) {
        if (oldVersion < 2) {
            createProgressSchema(db);
        }
        if (oldVersion < 3) {
            createLearningSchema(db);
            clearLegacyLearningData(db);
        }
    }

    static void createWordbookSchema(SQLiteDatabase db) {
        db.execSQL("CREATE TABLE IF NOT EXISTS " + TABLE_WORD_BOOKS + " ("
                + COLUMN_ID + " INTEGER PRIMARY KEY AUTOINCREMENT, "
                + COLUMN_CODE + " TEXT NOT NULL UNIQUE, "
                + COLUMN_NAME + " TEXT NOT NULL, "
                + COLUMN_SORT_ORDER + " INTEGER NOT NULL)");

        db.execSQL("CREATE TABLE IF NOT EXISTS " + TABLE_WORDS + " ("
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

        db.execSQL("CREATE INDEX IF NOT EXISTS idx_words_book_order ON " + TABLE_WORDS
                + " (" + COLUMN_BOOK_ID + ", " + COLUMN_SOURCE_ORDER + ")");
    }

    static void createProgressSchema(SQLiteDatabase db) {
        db.execSQL("CREATE TABLE IF NOT EXISTS " + TABLE_WORD_PROGRESS + " ("
                + COLUMN_WORD_ID + " INTEGER PRIMARY KEY, "
                + COLUMN_STATUS + " TEXT NOT NULL CHECK (" + COLUMN_STATUS
                + " IN ('KNOWN', 'UNCLEAR', 'UNKNOWN')), "
                + COLUMN_UPDATED_AT + " INTEGER NOT NULL, "
                + "FOREIGN KEY (" + COLUMN_WORD_ID + ") REFERENCES "
                + TABLE_WORDS + "(" + COLUMN_ID + ") ON DELETE CASCADE)");

        db.execSQL("CREATE TABLE IF NOT EXISTS " + TABLE_STUDY_SESSIONS + " ("
                + COLUMN_ID + " INTEGER PRIMARY KEY AUTOINCREMENT, "
                + COLUMN_BOOK_ID + " INTEGER NOT NULL, "
                + COLUMN_STATUS + " TEXT NOT NULL CHECK (" + COLUMN_STATUS
                + " IN ('ACTIVE', 'COMPLETED')), "
                + COLUMN_CURRENT_INDEX + " INTEGER NOT NULL DEFAULT 0, "
                + COLUMN_TOTAL_COUNT + " INTEGER NOT NULL, "
                + COLUMN_CREATED_AT + " INTEGER NOT NULL, "
                + COLUMN_COMPLETED_AT + " INTEGER, "
                + "FOREIGN KEY (" + COLUMN_BOOK_ID + ") REFERENCES "
                + TABLE_WORD_BOOKS + "(" + COLUMN_ID + ") ON DELETE CASCADE)");

        db.execSQL("CREATE UNIQUE INDEX IF NOT EXISTS idx_one_active_session_per_book"
                + " ON " + TABLE_STUDY_SESSIONS + " (" + COLUMN_BOOK_ID + ")"
                + " WHERE " + COLUMN_STATUS + " = 'ACTIVE'");

        db.execSQL("CREATE TABLE IF NOT EXISTS " + TABLE_STUDY_SESSION_WORDS + " ("
                + COLUMN_SESSION_ID + " INTEGER NOT NULL, "
                + COLUMN_POSITION + " INTEGER NOT NULL, "
                + COLUMN_WORD_ID + " INTEGER NOT NULL, "
                + COLUMN_RATING + " TEXT CHECK (" + COLUMN_RATING
                + " IS NULL OR " + COLUMN_RATING + " IN ('KNOWN', 'UNCLEAR', 'UNKNOWN')), "
                + "PRIMARY KEY (" + COLUMN_SESSION_ID + ", " + COLUMN_POSITION + "), "
                + "UNIQUE (" + COLUMN_SESSION_ID + ", " + COLUMN_WORD_ID + "), "
                + "FOREIGN KEY (" + COLUMN_SESSION_ID + ") REFERENCES "
                + TABLE_STUDY_SESSIONS + "(" + COLUMN_ID + ") ON DELETE CASCADE, "
                + "FOREIGN KEY (" + COLUMN_WORD_ID + ") REFERENCES "
                + TABLE_WORDS + "(" + COLUMN_ID + ") ON DELETE CASCADE)");
    }

    static void createLearningSchema(SQLiteDatabase db) {
        db.execSQL("CREATE TABLE IF NOT EXISTS " + TABLE_WORD_LEARNING + " ("
                + COLUMN_WORD_ID + " INTEGER PRIMARY KEY, "
                + COLUMN_LEARNED_AT + " INTEGER, "
                + COLUMN_LEARNED_DATE + " TEXT, "
                + COLUMN_WRONG_COUNT + " INTEGER NOT NULL DEFAULT 0 CHECK ("
                + COLUMN_WRONG_COUNT + " >= 0), "
                + COLUMN_LAST_WRONG_AT + " INTEGER, "
                + "FOREIGN KEY (" + COLUMN_WORD_ID + ") REFERENCES "
                + TABLE_WORDS + "(" + COLUMN_ID + ") ON DELETE CASCADE)");

        db.execSQL("CREATE INDEX IF NOT EXISTS idx_word_learning_learned_date ON "
                + TABLE_WORD_LEARNING + " (" + COLUMN_LEARNED_DATE + ")");

        db.execSQL("CREATE TABLE IF NOT EXISTS " + TABLE_LEARNING_ROUNDS + " ("
                + COLUMN_ID + " INTEGER PRIMARY KEY AUTOINCREMENT, "
                + COLUMN_BOOK_ID + " INTEGER NOT NULL, "
                + COLUMN_STATUS + " TEXT NOT NULL CHECK (" + COLUMN_STATUS
                + " IN ('ACTIVE', 'COMPLETED')), "
                + COLUMN_INITIAL_COUNT + " INTEGER NOT NULL CHECK ("
                + COLUMN_INITIAL_COUNT + " > 0), "
                + COLUMN_PENDING_COUNT + " INTEGER NOT NULL CHECK ("
                + COLUMN_PENDING_COUNT + " >= 0 AND " + COLUMN_PENDING_COUNT
                + " <= " + COLUMN_INITIAL_COUNT + "), "
                + COLUMN_CREATED_AT + " INTEGER NOT NULL, "
                + COLUMN_COMPLETED_AT + " INTEGER, "
                + "FOREIGN KEY (" + COLUMN_BOOK_ID + ") REFERENCES "
                + TABLE_WORD_BOOKS + "(" + COLUMN_ID + ") ON DELETE CASCADE)");

        db.execSQL("CREATE UNIQUE INDEX IF NOT EXISTS idx_one_active_round_per_book ON "
                + TABLE_LEARNING_ROUNDS + " (" + COLUMN_BOOK_ID + ") WHERE "
                + COLUMN_STATUS + " = 'ACTIVE'");

        db.execSQL("CREATE TABLE IF NOT EXISTS " + TABLE_LEARNING_ROUND_ITEMS + " ("
                + COLUMN_ROUND_ID + " INTEGER NOT NULL, "
                + COLUMN_WORD_ID + " INTEGER NOT NULL, "
                + COLUMN_INITIAL_POSITION + " INTEGER NOT NULL CHECK ("
                + COLUMN_INITIAL_POSITION + " >= 0), "
                + COLUMN_PENDING_ORDER + " INTEGER NOT NULL CHECK ("
                + COLUMN_PENDING_ORDER + " >= 0), "
                + COLUMN_CONFIRMED + " INTEGER NOT NULL DEFAULT 0 CHECK ("
                + COLUMN_CONFIRMED + " IN (0, 1)), "
                + COLUMN_ROUND_WRONG_COUNT + " INTEGER NOT NULL DEFAULT 0 CHECK ("
                + COLUMN_ROUND_WRONG_COUNT + " >= 0), "
                + COLUMN_LAST_ATTEMPT_AT + " INTEGER, "
                + "PRIMARY KEY (" + COLUMN_ROUND_ID + ", " + COLUMN_WORD_ID + "), "
                + "UNIQUE (" + COLUMN_ROUND_ID + ", " + COLUMN_INITIAL_POSITION + "), "
                + "UNIQUE (" + COLUMN_ROUND_ID + ", " + COLUMN_PENDING_ORDER + "), "
                + "FOREIGN KEY (" + COLUMN_ROUND_ID + ") REFERENCES "
                + TABLE_LEARNING_ROUNDS + "(" + COLUMN_ID + ") ON DELETE CASCADE, "
                + "FOREIGN KEY (" + COLUMN_WORD_ID + ") REFERENCES "
                + TABLE_WORDS + "(" + COLUMN_ID + ") ON DELETE CASCADE)");

        db.execSQL("CREATE INDEX IF NOT EXISTS idx_learning_round_items_word ON "
                + TABLE_LEARNING_ROUND_ITEMS + " (" + COLUMN_WORD_ID + ")");

        db.execSQL("CREATE TABLE IF NOT EXISTS " + TABLE_DAILY_BOOK_STATS + " ("
                + COLUMN_BOOK_ID + " INTEGER NOT NULL, "
                + COLUMN_STUDY_DATE + " TEXT NOT NULL, "
                + COLUMN_LEARNED_COUNT + " INTEGER NOT NULL DEFAULT 0 CHECK ("
                + COLUMN_LEARNED_COUNT + " >= 0), "
                + COLUMN_COMPLETED + " INTEGER NOT NULL DEFAULT 0 CHECK ("
                + COLUMN_COMPLETED + " IN (0, 1)), "
                + COLUMN_GOAL_AT_COMPLETION + " INTEGER, "
                + COLUMN_COMPLETED_AT + " INTEGER, "
                + "PRIMARY KEY (" + COLUMN_BOOK_ID + ", " + COLUMN_STUDY_DATE + "), "
                + "FOREIGN KEY (" + COLUMN_BOOK_ID + ") REFERENCES "
                + TABLE_WORD_BOOKS + "(" + COLUMN_ID + ") ON DELETE CASCADE)");

        db.execSQL("CREATE INDEX IF NOT EXISTS idx_daily_book_stats_completed_date ON "
                + TABLE_DAILY_BOOK_STATS + " (" + COLUMN_STUDY_DATE + ") WHERE "
                + COLUMN_COMPLETED + " = 1");
    }

    static void clearLegacyLearningData(SQLiteDatabase db) {
        db.execSQL("DELETE FROM " + TABLE_STUDY_SESSION_WORDS);
        db.execSQL("DELETE FROM " + TABLE_STUDY_SESSIONS);
        db.execSQL("DELETE FROM " + TABLE_WORD_PROGRESS);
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
        SQLiteDatabase db = getReadableDatabase();
        return queryWords(db,
                "SELECT w." + COLUMN_ID + ", w." + COLUMN_WORD + ", w." + COLUMN_PHONETIC
                        + ", w." + COLUMN_PART_OF_SPEECH + ", w." + COLUMN_MEANING
                        + ", w." + COLUMN_SOURCE_ORDER
                        + " FROM " + TABLE_WORDS + " w WHERE w." + COLUMN_BOOK_ID + " = ?"
                        + " ORDER BY w." + COLUMN_SOURCE_ORDER + " ASC, w." + COLUMN_ID + " ASC",
                new String[]{String.valueOf(bookId)});
    }

    public Word getWordById(long wordId) {
        String sql = "SELECT " + COLUMN_ID + ", " + COLUMN_WORD + ", " + COLUMN_PHONETIC
                + ", " + COLUMN_PART_OF_SPEECH + ", " + COLUMN_MEANING + ", "
                + COLUMN_SOURCE_ORDER + " FROM " + TABLE_WORDS + " WHERE " + COLUMN_ID + " = ?";
        try (Cursor cursor = getReadableDatabase().rawQuery(
                sql, new String[]{String.valueOf(wordId)})) {
            if (cursor.moveToFirst()) {
                return readWord(cursor, 0);
            }
        }
        return null;
    }

    public BookProgress getBookProgress(long bookId) {
        SQLiteDatabase db = getReadableDatabase();
        String[] bookArgs = new String[]{String.valueOf(bookId)};
        int total = queryCount(db,
                "SELECT COUNT(*) FROM " + TABLE_WORDS + " WHERE " + COLUMN_BOOK_ID + " = ?",
                bookArgs);
        int known = queryCount(db,
                "SELECT COUNT(*) FROM " + TABLE_WORD_PROGRESS + " p"
                        + " INNER JOIN " + TABLE_WORDS + " w ON w." + COLUMN_ID
                        + " = p." + COLUMN_WORD_ID
                        + " WHERE w." + COLUMN_BOOK_ID + " = ? AND p." + COLUMN_STATUS + " = ?",
                new String[]{String.valueOf(bookId), Rating.KNOWN.name()});
        int weak = queryCount(db,
                "SELECT COUNT(*) FROM " + TABLE_WORD_PROGRESS + " p"
                        + " INNER JOIN " + TABLE_WORDS + " w ON w." + COLUMN_ID
                        + " = p." + COLUMN_WORD_ID
                        + " WHERE w." + COLUMN_BOOK_ID + " = ? AND p." + COLUMN_STATUS
                        + " IN (?, ?)",
                new String[]{String.valueOf(bookId), Rating.UNCLEAR.name(), Rating.UNKNOWN.name()});
        int unseen = total - known - weak;
        if (unseen < 0) {
            throw new IllegalStateException("Progress counts exceed total words");
        }

        boolean hasActive = false;
        int activeCurrentIndex = 0;
        int activeTotal = 0;
        String activeSql = "SELECT " + COLUMN_CURRENT_INDEX + ", " + COLUMN_TOTAL_COUNT
                + " FROM " + TABLE_STUDY_SESSIONS + " WHERE " + COLUMN_BOOK_ID + " = ?"
                + " AND " + COLUMN_STATUS + " = ? LIMIT 1";
        try (Cursor cursor = db.rawQuery(activeSql,
                new String[]{String.valueOf(bookId), STATUS_ACTIVE})) {
            if (cursor.moveToFirst()) {
                hasActive = true;
                activeCurrentIndex = cursor.getInt(0);
                activeTotal = cursor.getInt(1);
            }
        }
        return new BookProgress(bookId, total, known, weak, unseen,
                hasActive, activeCurrentIndex, activeTotal);
    }

    public List<WeakWord> getWeakWords(long bookId) {
        return queryWeakWords(getReadableDatabase(), bookId);
    }

    private static List<WeakWord> queryWeakWords(SQLiteDatabase db, long bookId) {
        String sql = "SELECT w." + COLUMN_ID + ", w." + COLUMN_WORD + ", w." + COLUMN_PHONETIC
                + ", w." + COLUMN_PART_OF_SPEECH + ", w." + COLUMN_MEANING + ", w."
                + COLUMN_SOURCE_ORDER + ", p." + COLUMN_STATUS
                + " FROM " + TABLE_WORDS + " w"
                + " INNER JOIN " + TABLE_WORD_PROGRESS + " p ON p." + COLUMN_WORD_ID
                + " = w." + COLUMN_ID
                + " WHERE w." + COLUMN_BOOK_ID + " = ? AND p." + COLUMN_STATUS + " IN (?, ?)"
                + " ORDER BY CASE p." + COLUMN_STATUS + " WHEN ? THEN 0 ELSE 1 END,"
                + " w." + COLUMN_SOURCE_ORDER + " ASC, w." + COLUMN_ID + " ASC";
        String[] args = new String[]{
                String.valueOf(bookId),
                Rating.UNKNOWN.name(),
                Rating.UNCLEAR.name(),
                Rating.UNKNOWN.name()
        };
        List<WeakWord> weakWords = new ArrayList<>();
        try (Cursor cursor = db.rawQuery(sql, args)) {
            while (cursor.moveToNext()) {
                Word word = readWord(cursor, 0);
                Rating status = Rating.valueOf(cursor.getString(6));
                weakWords.add(new WeakWord(word, status));
            }
        }
        return weakWords;
    }
    public StudySession getSessionById(long sessionId) {
        return loadSession(getReadableDatabase(), sessionId);
    }

    public StudySession getOrCreateActiveSession(long bookId) {
        SQLiteDatabase db = getWritableDatabase();
        long sessionId;
        db.beginTransaction();
        try {
            StudySession existing = loadActiveSession(db, bookId);
            if (existing != null) {
                db.setTransactionSuccessful();
                return existing;
            }

            List<Word> unseenWords = queryWords(db,
                    "SELECT w." + COLUMN_ID + ", w." + COLUMN_WORD + ", w." + COLUMN_PHONETIC
                            + ", w." + COLUMN_PART_OF_SPEECH + ", w." + COLUMN_MEANING
                            + ", w." + COLUMN_SOURCE_ORDER
                            + " FROM " + TABLE_WORDS + " w"
                            + " LEFT JOIN " + TABLE_WORD_PROGRESS + " p ON p."
                            + COLUMN_WORD_ID + " = w." + COLUMN_ID
                            + " WHERE w." + COLUMN_BOOK_ID + " = ? AND p." + COLUMN_WORD_ID
                            + " IS NULL"
                            + " ORDER BY w." + COLUMN_SOURCE_ORDER + " ASC, w." + COLUMN_ID
                            + " ASC",
                    new String[]{String.valueOf(bookId)});
            List<WeakWord> weakWords = queryWeakWords(db, bookId);
            List<Word> selectedWords = StudyQueuePolicy.buildPrioritizedQueue(
                    weakWords, unseenWords);
            if (selectedWords.isEmpty()) {
                db.setTransactionSuccessful();
                return null;
            }

            long now = System.currentTimeMillis();
            ContentValues sessionValues = new ContentValues();
            sessionValues.put(COLUMN_BOOK_ID, bookId);
            sessionValues.put(COLUMN_STATUS, STATUS_ACTIVE);
            sessionValues.put(COLUMN_CURRENT_INDEX, 0);
            sessionValues.put(COLUMN_TOTAL_COUNT, selectedWords.size());
            sessionValues.put(COLUMN_CREATED_AT, now);
            sessionId = db.insertOrThrow(TABLE_STUDY_SESSIONS, null, sessionValues);

            for (int position = 0; position < selectedWords.size(); position++) {
                ContentValues wordValues = new ContentValues();
                wordValues.put(COLUMN_SESSION_ID, sessionId);
                wordValues.put(COLUMN_POSITION, position);
                wordValues.put(COLUMN_WORD_ID, selectedWords.get(position).getId());
                wordValues.putNull(COLUMN_RATING);
                db.insertOrThrow(TABLE_STUDY_SESSION_WORDS, null, wordValues);
            }
            db.setTransactionSuccessful();
        } finally {
            db.endTransaction();
        }
        return loadSession(db, sessionId);
    }

    public StudySession saveRating(long sessionId, int expectedPosition,
                                   long expectedWordId, Rating rating) {
        if (rating == null) {
            throw new IllegalArgumentException("Rating must not be null");
        }

        SQLiteDatabase db = getWritableDatabase();
        db.beginTransaction();
        try {
            String status;
            int currentIndex;
            int totalCount;
            try (Cursor session = db.query(
                    TABLE_STUDY_SESSIONS,
                    new String[]{COLUMN_STATUS, COLUMN_CURRENT_INDEX, COLUMN_TOTAL_COUNT},
                    COLUMN_ID + " = ?",
                    new String[]{String.valueOf(sessionId)},
                    null, null, null)) {
                if (!session.moveToFirst()) {
                    throw new IllegalStateException("Study session not found");
                }
                status = session.getString(0);
                currentIndex = session.getInt(1);
                totalCount = session.getInt(2);
            }
            if (!STATUS_ACTIVE.equals(status)) {
                throw new IllegalStateException("Study session is not active");
            }
            if (currentIndex != expectedPosition) {
                throw new IllegalStateException("Stale study position");
            }

            long storedWordId;
            String existingRating;
            try (Cursor row = db.query(
                    TABLE_STUDY_SESSION_WORDS,
                    new String[]{COLUMN_WORD_ID, COLUMN_RATING},
                    COLUMN_SESSION_ID + " = ? AND " + COLUMN_POSITION + " = ?",
                    new String[]{String.valueOf(sessionId), String.valueOf(expectedPosition)},
                    null, null, null)) {
                if (!row.moveToFirst()) {
                    throw new IllegalStateException("Study card not found");
                }
                storedWordId = row.getLong(0);
                existingRating = row.isNull(1) ? null : row.getString(1);
            }
            if (storedWordId != expectedWordId) {
                throw new IllegalStateException("Study card does not match position");
            }
            if (existingRating != null) {
                throw new IllegalStateException("Study card was already rated");
            }

            long now = System.currentTimeMillis();
            ContentValues ratingValues = new ContentValues();
            ratingValues.put(COLUMN_RATING, rating.name());
            int updatedRows = db.update(
                    TABLE_STUDY_SESSION_WORDS,
                    ratingValues,
                    COLUMN_SESSION_ID + " = ? AND " + COLUMN_POSITION + " = ? AND "
                            + COLUMN_RATING + " IS NULL",
                    new String[]{String.valueOf(sessionId), String.valueOf(expectedPosition)});
            if (updatedRows != 1) {
                throw new IllegalStateException("Unable to save card rating");
            }

            ContentValues progressValues = new ContentValues();
            progressValues.put(COLUMN_WORD_ID, storedWordId);
            progressValues.put(COLUMN_STATUS, rating.name());
            progressValues.put(COLUMN_UPDATED_AT, now);
            long progressRow = db.insertWithOnConflict(
                    TABLE_WORD_PROGRESS,
                    null,
                    progressValues,
                    SQLiteDatabase.CONFLICT_REPLACE);
            if (progressRow == -1) {
                throw new IllegalStateException("Unable to save word progress");
            }

            int nextIndex = currentIndex + 1;
            boolean completed = nextIndex >= totalCount;
            ContentValues sessionValues = new ContentValues();
            sessionValues.put(COLUMN_CURRENT_INDEX, nextIndex);
            if (completed) {
                sessionValues.put(COLUMN_STATUS, STATUS_COMPLETED);
                sessionValues.put(COLUMN_COMPLETED_AT, now);
            }
            int updatedSession = db.update(
                    TABLE_STUDY_SESSIONS,
                    sessionValues,
                    COLUMN_ID + " = ? AND " + COLUMN_STATUS + " = ? AND "
                            + COLUMN_CURRENT_INDEX + " = ?",
                    new String[]{String.valueOf(sessionId), STATUS_ACTIVE,
                            String.valueOf(currentIndex)});
            if (updatedSession != 1) {
                throw new IllegalStateException("Unable to advance study session");
            }

            db.setTransactionSuccessful();
        } finally {
            db.endTransaction();
        }
        return loadSession(db, sessionId);
    }

    private StudySession loadActiveSession(SQLiteDatabase db, long bookId) {
        try (Cursor cursor = db.query(
                TABLE_STUDY_SESSIONS,
                new String[]{COLUMN_ID},
                COLUMN_BOOK_ID + " = ? AND " + COLUMN_STATUS + " = ?",
                new String[]{String.valueOf(bookId), STATUS_ACTIVE},
                null, null, null, "1")) {
            if (cursor.moveToFirst()) {
                return loadSession(db, cursor.getLong(0));
            }
        }
        return null;
    }

    private StudySession loadSession(SQLiteDatabase db, long sessionId) {
        String sql = "SELECT s." + COLUMN_ID + ", s." + COLUMN_BOOK_ID + ", s." + COLUMN_STATUS
                + ", s." + COLUMN_CURRENT_INDEX + ", s." + COLUMN_TOTAL_COUNT
                + ", sw." + COLUMN_RATING + ", w." + COLUMN_ID + ", w." + COLUMN_WORD
                + ", w." + COLUMN_PHONETIC + ", w." + COLUMN_PART_OF_SPEECH
                + ", w." + COLUMN_MEANING + ", w." + COLUMN_SOURCE_ORDER
                + " FROM " + TABLE_STUDY_SESSIONS + " s"
                + " INNER JOIN " + TABLE_STUDY_SESSION_WORDS + " sw ON sw."
                + COLUMN_SESSION_ID + " = s." + COLUMN_ID
                + " INNER JOIN " + TABLE_WORDS + " w ON w." + COLUMN_ID + " = sw."
                + COLUMN_WORD_ID
                + " WHERE s." + COLUMN_ID + " = ? ORDER BY sw." + COLUMN_POSITION + " ASC";
        try (Cursor cursor = db.rawQuery(sql, new String[]{String.valueOf(sessionId)})) {
            if (!cursor.moveToFirst()) {
                return null;
            }
            long id = cursor.getLong(0);
            long bookId = cursor.getLong(1);
            boolean active = STATUS_ACTIVE.equals(cursor.getString(2));
            int currentIndex = cursor.getInt(3);
            int totalCount = cursor.getInt(4);
            List<Word> words = new ArrayList<>();
            List<Rating> ratings = new ArrayList<>();
            do {
                Rating rating = cursor.isNull(5) ? null : Rating.valueOf(cursor.getString(5));
                ratings.add(rating);
                words.add(new Word(
                        cursor.getLong(6),
                        cursor.getString(7),
                        cursor.getString(8),
                        cursor.getString(9),
                        cursor.getString(10),
                        cursor.getInt(11)));
            } while (cursor.moveToNext());
            return new StudySession(id, bookId, active, currentIndex, totalCount, words, ratings);
        }
    }

    private static List<Word> queryWords(SQLiteDatabase db, String sql, String[] args) {
        List<Word> words = new ArrayList<>();
        try (Cursor cursor = db.rawQuery(sql, args)) {
            while (cursor.moveToNext()) {
                words.add(readWord(cursor, 0));
            }
        }
        return words;
    }

    private static Word readWord(Cursor cursor, int offset) {
        return new Word(
                cursor.getLong(offset),
                cursor.getString(offset + 1),
                cursor.getString(offset + 2),
                cursor.getString(offset + 3),
                cursor.getString(offset + 4),
                cursor.getInt(offset + 5));
    }

    private static int queryCount(SQLiteDatabase db, String sql, String[] args) {
        try (Cursor cursor = db.rawQuery(sql, args)) {
            if (!cursor.moveToFirst()) {
                return 0;
            }
            return cursor.getInt(0);
        }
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