package com.example.cardflow;

import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteStatement;

import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.function.LongSupplier;

public final class LearningRepository implements AutoCloseable {

    private final CardFlowDatabaseHelper helper;
    private final boolean ownsHelper;
    private final LongSupplier clock;

    public LearningRepository(Context context) {
        this(new CardFlowDatabaseHelper(context), true, System::currentTimeMillis);
    }

    LearningRepository(CardFlowDatabaseHelper helper) {
        this(helper, false, System::currentTimeMillis);
    }

    LearningRepository(CardFlowDatabaseHelper helper, LongSupplier clock) {
        this(helper, false, clock);
    }

    private LearningRepository(CardFlowDatabaseHelper helper, boolean ownsHelper,
                               LongSupplier clock) {
        if (helper == null || clock == null) {
            throw new IllegalArgumentException("Repository dependencies are required");
        }
        this.helper = helper;
        this.ownsHelper = ownsHelper;
        this.clock = clock;
    }

    @Override
    public void close() {
        if (ownsHelper) {
            helper.close();
        }
    }

    public LearningRound getOrCreateActiveRound(long bookId, int dailyGoal) {
        requirePositive(bookId, "bookId");
        requirePositive(dailyGoal, "dailyGoal");

        SQLiteDatabase db = helper.getWritableDatabase();
        long roundId = -1L;
        db.beginTransaction();
        try {
            LearningRound existing = findActiveRound(db, bookId);
            if (existing != null) {
                db.setTransactionSuccessful();
                return existing;
            }

            List<Word> candidates = queryWords(db,
                    "SELECT w." + CardFlowDatabaseHelper.COLUMN_ID + ", w."
                            + CardFlowDatabaseHelper.COLUMN_WORD + ", w."
                            + CardFlowDatabaseHelper.COLUMN_PHONETIC + ", w."
                            + CardFlowDatabaseHelper.COLUMN_PART_OF_SPEECH + ", w."
                            + CardFlowDatabaseHelper.COLUMN_MEANING + ", w."
                            + CardFlowDatabaseHelper.COLUMN_SOURCE_ORDER
                            + " FROM " + CardFlowDatabaseHelper.TABLE_WORDS + " w"
                            + " LEFT JOIN " + CardFlowDatabaseHelper.TABLE_WORD_LEARNING + " wl ON wl."
                            + CardFlowDatabaseHelper.COLUMN_WORD_ID + " = w."
                            + CardFlowDatabaseHelper.COLUMN_ID
                            + " WHERE w." + CardFlowDatabaseHelper.COLUMN_BOOK_ID + " = ?"
                            + " AND (wl." + CardFlowDatabaseHelper.COLUMN_WORD_ID + " IS NULL OR wl."
                            + CardFlowDatabaseHelper.COLUMN_LEARNED_AT + " IS NULL)"
                            + " ORDER BY w." + CardFlowDatabaseHelper.COLUMN_SOURCE_ORDER + " ASC, w."
                            + CardFlowDatabaseHelper.COLUMN_ID + " ASC",
                    new String[]{String.valueOf(bookId)});
            List<Word> selectedWords = MasteryQueue.selectInitialWords(candidates, dailyGoal);
            if (selectedWords.isEmpty()) {
                db.setTransactionSuccessful();
                return null;
            }

            long now = clock.getAsLong();
            ContentValues roundValues = new ContentValues();
            roundValues.put(CardFlowDatabaseHelper.COLUMN_BOOK_ID, bookId);
            roundValues.put(CardFlowDatabaseHelper.COLUMN_STATUS,
                    CardFlowDatabaseHelper.STATUS_ACTIVE);
            roundValues.put(CardFlowDatabaseHelper.COLUMN_INITIAL_COUNT, selectedWords.size());
            roundValues.put(CardFlowDatabaseHelper.COLUMN_PENDING_COUNT, selectedWords.size());
            roundValues.put(CardFlowDatabaseHelper.COLUMN_CREATED_AT, now);
            roundId = db.insertOrThrow(
                    CardFlowDatabaseHelper.TABLE_LEARNING_ROUNDS, null, roundValues);

            for (int position = 0; position < selectedWords.size(); position++) {
                ContentValues itemValues = new ContentValues();
                itemValues.put(CardFlowDatabaseHelper.COLUMN_ROUND_ID, roundId);
                itemValues.put(CardFlowDatabaseHelper.COLUMN_WORD_ID,
                        selectedWords.get(position).getId());
                itemValues.put(CardFlowDatabaseHelper.COLUMN_INITIAL_POSITION, position);
                itemValues.put(CardFlowDatabaseHelper.COLUMN_PENDING_ORDER, position);
                itemValues.put(CardFlowDatabaseHelper.COLUMN_CONFIRMED, 0);
                itemValues.put(CardFlowDatabaseHelper.COLUMN_ROUND_WRONG_COUNT, 0);
                db.insertOrThrow(
                        CardFlowDatabaseHelper.TABLE_LEARNING_ROUND_ITEMS, null, itemValues);
            }
            db.setTransactionSuccessful();
        } finally {
            db.endTransaction();
        }
        return loadRound(db, roundId);
    }

    public RoundSnapshot getRoundSnapshot(long roundId) {
        requirePositive(roundId, "roundId");
        return loadRoundSnapshot(helper.getReadableDatabase(), roundId);
    }

    public LearningRound getActiveRound(long bookId) {
        requirePositive(bookId, "bookId");
        return findActiveRound(helper.getReadableDatabase(), bookId);
    }
    public RoundSnapshot recordMistake(long roundId, long wordId) {
        requirePositive(roundId, "roundId");
        requirePositive(wordId, "wordId");

        SQLiteDatabase db = helper.getWritableDatabase();
        db.beginTransaction();
        try {
            RoundHead head = requireActiveHead(db, roundId, wordId);
            long nextPendingOrder = queryLong(db,
                    "SELECT COALESCE(MAX(" + CardFlowDatabaseHelper.COLUMN_PENDING_ORDER
                            + "), -1) + 1 FROM "
                            + CardFlowDatabaseHelper.TABLE_LEARNING_ROUND_ITEMS
                            + " WHERE " + CardFlowDatabaseHelper.COLUMN_ROUND_ID + " = ?",
                    new String[]{String.valueOf(roundId)});
            long now = clock.getAsLong();

            db.execSQL("INSERT INTO " + CardFlowDatabaseHelper.TABLE_WORD_LEARNING + " ("
                            + CardFlowDatabaseHelper.COLUMN_WORD_ID + ", "
                            + CardFlowDatabaseHelper.COLUMN_WRONG_COUNT + ", "
                            + CardFlowDatabaseHelper.COLUMN_LAST_WRONG_AT + ")"
                            + " VALUES (?, 1, ?)"
                            + " ON CONFLICT(" + CardFlowDatabaseHelper.COLUMN_WORD_ID + ") DO UPDATE SET "
                            + CardFlowDatabaseHelper.COLUMN_WRONG_COUNT + " = "
                            + CardFlowDatabaseHelper.TABLE_WORD_LEARNING + "."
                            + CardFlowDatabaseHelper.COLUMN_WRONG_COUNT + " + 1, "
                            + CardFlowDatabaseHelper.COLUMN_LAST_WRONG_AT + " = excluded."
                            + CardFlowDatabaseHelper.COLUMN_LAST_WRONG_AT,
                    new Object[]{wordId, now});

            int updated;
            try (SQLiteStatement statement = db.compileStatement(
                    "UPDATE " + CardFlowDatabaseHelper.TABLE_LEARNING_ROUND_ITEMS
                            + " SET " + CardFlowDatabaseHelper.COLUMN_PENDING_ORDER + " = ?, "
                            + CardFlowDatabaseHelper.COLUMN_ROUND_WRONG_COUNT + " = "
                            + CardFlowDatabaseHelper.COLUMN_ROUND_WRONG_COUNT + " + 1, "
                            + CardFlowDatabaseHelper.COLUMN_LAST_ATTEMPT_AT + " = ?"
                            + " WHERE " + CardFlowDatabaseHelper.COLUMN_ROUND_ID + " = ?"
                            + " AND " + CardFlowDatabaseHelper.COLUMN_WORD_ID + " = ?"
                            + " AND " + CardFlowDatabaseHelper.COLUMN_CONFIRMED + " = 0"
                            + " AND " + CardFlowDatabaseHelper.COLUMN_PENDING_ORDER + " = ?")) {
                statement.bindLong(1, nextPendingOrder);
                statement.bindLong(2, now);
                statement.bindLong(3, roundId);
                statement.bindLong(4, wordId);
                statement.bindLong(5, head.pendingOrder);
                updated = statement.executeUpdateDelete();
            }
            if (updated != 1) {
                throw new IllegalStateException("Unable to update the current round item");
            }
            db.setTransactionSuccessful();
        } finally {
            db.endTransaction();
        }
        return loadRoundSnapshot(db, roundId);
    }

    public RoundSnapshot confirmKnown(long roundId, long wordId, String today, int dailyGoal) {
        requirePositive(roundId, "roundId");
        requirePositive(wordId, "wordId");
        LocalDate studyDate = parseDate(today);
        requirePositive(dailyGoal, "dailyGoal");

        SQLiteDatabase db = helper.getWritableDatabase();
        db.beginTransaction();
        try {
            RoundHead head = requireActiveHead(db, roundId, wordId);
            long now = clock.getAsLong();

            int updated;
            try (SQLiteStatement statement = db.compileStatement(
                    "UPDATE " + CardFlowDatabaseHelper.TABLE_LEARNING_ROUND_ITEMS
                            + " SET " + CardFlowDatabaseHelper.COLUMN_CONFIRMED + " = 1, "
                            + CardFlowDatabaseHelper.COLUMN_LAST_ATTEMPT_AT + " = ?"
                            + " WHERE " + CardFlowDatabaseHelper.COLUMN_ROUND_ID + " = ?"
                            + " AND " + CardFlowDatabaseHelper.COLUMN_WORD_ID + " = ?"
                            + " AND " + CardFlowDatabaseHelper.COLUMN_CONFIRMED + " = 0"
                            + " AND " + CardFlowDatabaseHelper.COLUMN_PENDING_ORDER + " = ?")) {
                statement.bindLong(1, now);
                statement.bindLong(2, roundId);
                statement.bindLong(3, wordId);
                statement.bindLong(4, head.pendingOrder);
                updated = statement.executeUpdateDelete();
            }
            if (updated != 1) {
                throw new IllegalStateException("Unable to confirm the current round item");
            }

            boolean firstMastered = markWordLearnedIfNeeded(
                    db, wordId, now, studyDate.toString());
            if (firstMastered) {
                incrementDailyLearnedCount(db, head.round.getBookId(), studyDate);
            }

            int newPendingCount = head.round.getPendingCount() - 1;
            ContentValues roundValues = new ContentValues();
            roundValues.put(CardFlowDatabaseHelper.COLUMN_PENDING_COUNT, newPendingCount);
            if (newPendingCount == 0) {
                roundValues.put(CardFlowDatabaseHelper.COLUMN_STATUS,
                        CardFlowDatabaseHelper.STATUS_COMPLETED);
                roundValues.put(CardFlowDatabaseHelper.COLUMN_COMPLETED_AT, now);
            }
            int roundRows = db.update(
                    CardFlowDatabaseHelper.TABLE_LEARNING_ROUNDS,
                    roundValues,
                    CardFlowDatabaseHelper.COLUMN_ID + " = ? AND "
                            + CardFlowDatabaseHelper.COLUMN_STATUS + " = ? AND "
                            + CardFlowDatabaseHelper.COLUMN_PENDING_COUNT + " = ?",
                    new String[]{String.valueOf(roundId), CardFlowDatabaseHelper.STATUS_ACTIVE,
                            String.valueOf(head.round.getPendingCount())});
            if (roundRows != 1) {
                throw new IllegalStateException("Unable to advance the active learning round");
            }

            int learnedCount = queryDailyLearnedCount(
                    db, head.round.getBookId(), studyDate.toString());
            boolean bookFinished = countUnmasteredWords(db, head.round.getBookId()) == 0;
            applyDailyCompletionIfEligible(
                    db, head.round.getBookId(), studyDate, dailyGoal,
                    learnedCount, bookFinished, now);

            db.setTransactionSuccessful();
        } finally {
            db.endTransaction();
        }
        return loadRoundSnapshot(db, roundId);
    }
    public DailyBookStats reconcileDailyCompletion(long bookId, String today, int dailyGoal) {
        requirePositive(bookId, "bookId");
        LocalDate studyDate = parseDate(today);
        requirePositive(dailyGoal, "dailyGoal");

        SQLiteDatabase db = helper.getWritableDatabase();
        db.beginTransaction();
        try {
            DailyBookStats existing = loadDailyStats(db, bookId, studyDate);
            boolean alreadyCompleted = existing != null && existing.isCompleted();
            int learnedCount = existing == null ? 0 : existing.getLearnedCount();
            boolean bookFinished = !alreadyCompleted && learnedCount > 0
                    && countUnmasteredWords(db, bookId) == 0;
            if (DailyLearningCalculator.shouldReconcileDailyCompletion(
                    alreadyCompleted, learnedCount, dailyGoal, bookFinished)) {
                applyDailyCompletionIfEligible(
                        db, bookId, studyDate, dailyGoal, learnedCount,
                        bookFinished, clock.getAsLong());
            }
            db.setTransactionSuccessful();
        } finally {
            db.endTransaction();
        }
        return getDailyBookStats(db, bookId, studyDate);
    }

    public DailyBookStats getDailyBookStats(long bookId, String today) {
        requirePositive(bookId, "bookId");
        return getDailyBookStats(helper.getReadableDatabase(), bookId, parseDate(today));
    }

    public BookLearningSummary getBookLearningSummary(long bookId) {
        requirePositive(bookId, "bookId");
        SQLiteDatabase db = helper.getReadableDatabase();
        String sql = "SELECT COUNT(w." + CardFlowDatabaseHelper.COLUMN_ID + "),"
                + " COALESCE(SUM(CASE WHEN wl." + CardFlowDatabaseHelper.COLUMN_LEARNED_AT
                + " IS NOT NULL THEN 1 ELSE 0 END), 0)"
                + " FROM " + CardFlowDatabaseHelper.TABLE_WORDS + " w"
                + " LEFT JOIN " + CardFlowDatabaseHelper.TABLE_WORD_LEARNING + " wl ON wl."
                + CardFlowDatabaseHelper.COLUMN_WORD_ID + " = w."
                + CardFlowDatabaseHelper.COLUMN_ID
                + " WHERE w." + CardFlowDatabaseHelper.COLUMN_BOOK_ID + " = ?";
        try (Cursor cursor = db.rawQuery(sql, new String[]{String.valueOf(bookId)})) {
            if (!cursor.moveToFirst()) {
                return new BookLearningSummary(bookId, 0, 0);
            }
            return new BookLearningSummary(bookId, cursor.getInt(0), cursor.getInt(1));
        }
    }

    public TodayBookState getTodayBookState(long bookId, String today, int dailyGoal) {
        requirePositive(bookId, "bookId");
        LocalDate studyDate = parseDate(today);
        requirePositive(dailyGoal, "dailyGoal");
        SQLiteDatabase db = helper.getReadableDatabase();
        BookLearningSummary summary = getBookLearningSummary(bookId);
        DailyBookStats stats = loadDailyStats(db, bookId, studyDate);
        int learnedCount = stats == null ? 0 : stats.getLearnedCount();
        boolean completed = stats != null && stats.isCompleted();
        return new TodayBookState(bookId, studyDate, learnedCount, dailyGoal,
                completed, summary.isBookFinished());
    }

    public Set<LocalDate> getCompletedDates() {
        SQLiteDatabase db = helper.getReadableDatabase();
        String sql = "SELECT DISTINCT " + CardFlowDatabaseHelper.COLUMN_STUDY_DATE
                + " FROM " + CardFlowDatabaseHelper.TABLE_DAILY_BOOK_STATS
                + " WHERE " + CardFlowDatabaseHelper.COLUMN_COMPLETED + " = 1"
                + " ORDER BY " + CardFlowDatabaseHelper.COLUMN_STUDY_DATE + " ASC";
        Set<LocalDate> dates = new LinkedHashSet<>();
        try (Cursor cursor = db.rawQuery(sql, null)) {
            while (cursor.moveToNext()) {
                dates.add(parseDate(cursor.getString(0)));
            }
        }
        return Collections.unmodifiableSet(dates);
    }

    public HomeDashboardState getHomeDashboardState(long bookId, String today, int dailyGoal) {
        requirePositive(bookId, "bookId");
        LocalDate studyDate = parseDate(today);
        requirePositive(dailyGoal, "dailyGoal");
        BookLearningSummary summary = getBookLearningSummary(bookId);
        TodayBookState todayState = getTodayBookState(bookId, today, dailyGoal);
        int streak = DailyLearningCalculator.computeStreak(getCompletedDates(), studyDate);
        int estimatedDays = DailyLearningCalculator.estimatedDays(
                summary.getRemainingCount(), dailyGoal);
        LearningRound activeRound = getActiveRound(bookId);
        boolean hasActiveRound = activeRound != null;
        int activeRemaining = hasActiveRound ? activeRound.getPendingCount() : 0;
        return new HomeDashboardState(summary, todayState, streak, estimatedDays,
                hasActiveRound, activeRemaining);
    }

    public List<LearnedWordItem> getLearnedReviewWords(long bookId) {
        requirePositive(bookId, "bookId");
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
                + " WHERE w." + CardFlowDatabaseHelper.COLUMN_BOOK_ID + " = ?"
                + " AND wl." + CardFlowDatabaseHelper.COLUMN_LEARNED_AT + " IS NOT NULL"
                + " ORDER BY wl." + CardFlowDatabaseHelper.COLUMN_WRONG_COUNT + " DESC,"
                + " CASE WHEN wl." + CardFlowDatabaseHelper.COLUMN_LAST_WRONG_AT
                + " IS NULL THEN 1 ELSE 0 END ASC,"
                + " wl." + CardFlowDatabaseHelper.COLUMN_LAST_WRONG_AT + " DESC,"
                + " w." + CardFlowDatabaseHelper.COLUMN_SOURCE_ORDER + " ASC,"
                + " w." + CardFlowDatabaseHelper.COLUMN_ID + " ASC";
        List<LearnedWordItem> words = new ArrayList<>();
        try (Cursor cursor = helper.getReadableDatabase().rawQuery(
                sql, new String[]{String.valueOf(bookId)})) {
            while (cursor.moveToNext()) {
                Word word = readWord(cursor, 0);
                int wrongCount = cursor.getInt(6);
                Long lastWrongAt = cursor.isNull(7) ? null : cursor.getLong(7);
                words.add(new LearnedWordItem(word, wrongCount, lastWrongAt));
            }
        }
        Collections.sort(words, ReviewSort.INSTANCE);
        return Collections.unmodifiableList(words);
    }
    private LearningRound findActiveRound(SQLiteDatabase db, long bookId) {
        String sql = "SELECT " + CardFlowDatabaseHelper.COLUMN_ID + ", "
                + CardFlowDatabaseHelper.COLUMN_BOOK_ID + ", "
                + CardFlowDatabaseHelper.COLUMN_STATUS + ", "
                + CardFlowDatabaseHelper.COLUMN_INITIAL_COUNT + ", "
                + CardFlowDatabaseHelper.COLUMN_PENDING_COUNT + ", "
                + CardFlowDatabaseHelper.COLUMN_CREATED_AT + ", "
                + CardFlowDatabaseHelper.COLUMN_COMPLETED_AT
                + " FROM " + CardFlowDatabaseHelper.TABLE_LEARNING_ROUNDS
                + " WHERE " + CardFlowDatabaseHelper.COLUMN_BOOK_ID + " = ? AND "
                + CardFlowDatabaseHelper.COLUMN_STATUS + " = ? LIMIT 1";
        try (Cursor cursor = db.rawQuery(sql, new String[]{String.valueOf(bookId),
                CardFlowDatabaseHelper.STATUS_ACTIVE})) {
            return cursor.moveToFirst() ? readRound(cursor) : null;
        }
    }

    private LearningRound loadRound(SQLiteDatabase db, long roundId) {
        String sql = "SELECT " + CardFlowDatabaseHelper.COLUMN_ID + ", "
                + CardFlowDatabaseHelper.COLUMN_BOOK_ID + ", "
                + CardFlowDatabaseHelper.COLUMN_STATUS + ", "
                + CardFlowDatabaseHelper.COLUMN_INITIAL_COUNT + ", "
                + CardFlowDatabaseHelper.COLUMN_PENDING_COUNT + ", "
                + CardFlowDatabaseHelper.COLUMN_CREATED_AT + ", "
                + CardFlowDatabaseHelper.COLUMN_COMPLETED_AT
                + " FROM " + CardFlowDatabaseHelper.TABLE_LEARNING_ROUNDS
                + " WHERE " + CardFlowDatabaseHelper.COLUMN_ID + " = ?";
        try (Cursor cursor = db.rawQuery(sql, new String[]{String.valueOf(roundId)})) {
            return cursor.moveToFirst() ? readRound(cursor) : null;
        }
    }

    private static LearningRound readRound(Cursor cursor) {
        Long completedAt = cursor.isNull(6) ? null : cursor.getLong(6);
        return new LearningRound(
                cursor.getLong(0),
                cursor.getLong(1),
                cursor.getString(2),
                cursor.getInt(3),
                cursor.getInt(4),
                cursor.getLong(5),
                completedAt);
    }

    private RoundSnapshot loadRoundSnapshot(SQLiteDatabase db, long roundId) {
        LearningRound round = loadRound(db, roundId);
        if (round == null) {
            return null;
        }
        String sql = "SELECT w." + CardFlowDatabaseHelper.COLUMN_ID + ", w."
                + CardFlowDatabaseHelper.COLUMN_WORD + ", w."
                + CardFlowDatabaseHelper.COLUMN_PHONETIC + ", w."
                + CardFlowDatabaseHelper.COLUMN_PART_OF_SPEECH + ", w."
                + CardFlowDatabaseHelper.COLUMN_MEANING + ", w."
                + CardFlowDatabaseHelper.COLUMN_SOURCE_ORDER + ", i."
                + CardFlowDatabaseHelper.COLUMN_INITIAL_POSITION + ", i."
                + CardFlowDatabaseHelper.COLUMN_PENDING_ORDER + ", i."
                + CardFlowDatabaseHelper.COLUMN_CONFIRMED + ", i."
                + CardFlowDatabaseHelper.COLUMN_ROUND_WRONG_COUNT + ", i."
                + CardFlowDatabaseHelper.COLUMN_LAST_ATTEMPT_AT
                + " FROM " + CardFlowDatabaseHelper.TABLE_LEARNING_ROUND_ITEMS + " i"
                + " INNER JOIN " + CardFlowDatabaseHelper.TABLE_WORDS + " w ON w."
                + CardFlowDatabaseHelper.COLUMN_ID + " = i."
                + CardFlowDatabaseHelper.COLUMN_WORD_ID
                + " WHERE i." + CardFlowDatabaseHelper.COLUMN_ROUND_ID + " = ?"
                + " ORDER BY i." + CardFlowDatabaseHelper.COLUMN_INITIAL_POSITION + " ASC";
        List<LearningRoundItem> items = new ArrayList<>();
        try (Cursor cursor = db.rawQuery(sql, new String[]{String.valueOf(roundId)})) {
            while (cursor.moveToNext()) {
                Word word = readWord(cursor, 0);
                int initialPosition = cursor.getInt(6);
                int pendingOrder = cursor.getInt(7);
                boolean confirmed = cursor.getInt(8) == 1;
                int roundWrongCount = cursor.getInt(9);
                Long lastAttemptAt = cursor.isNull(10) ? null : cursor.getLong(10);
                items.add(new LearningRoundItem(word, initialPosition, pendingOrder,
                        confirmed, roundWrongCount, lastAttemptAt));
            }
        }
        return new RoundSnapshot(round, items);
    }

    private RoundHead requireActiveHead(SQLiteDatabase db, long roundId, long wordId) {
        LearningRound round = loadRound(db, roundId);
        if (round == null) {
            throw new IllegalStateException("Learning round not found: " + roundId);
        }
        if (!round.isActive()) {
            throw new IllegalStateException("Learning round is not active: " + roundId);
        }
        String sql = "SELECT " + CardFlowDatabaseHelper.COLUMN_WORD_ID + ", "
                + CardFlowDatabaseHelper.COLUMN_PENDING_ORDER
                + " FROM " + CardFlowDatabaseHelper.TABLE_LEARNING_ROUND_ITEMS
                + " WHERE " + CardFlowDatabaseHelper.COLUMN_ROUND_ID + " = ? AND "
                + CardFlowDatabaseHelper.COLUMN_CONFIRMED + " = 0"
                + " ORDER BY " + CardFlowDatabaseHelper.COLUMN_PENDING_ORDER + " ASC LIMIT 1";
        try (Cursor cursor = db.rawQuery(sql, new String[]{String.valueOf(roundId)})) {
            if (!cursor.moveToFirst()) {
                throw new IllegalStateException("Active round has no pending items");
            }
            long headWordId = cursor.getLong(0);
            int headPendingOrder = cursor.getInt(1);
            if (headWordId != wordId) {
                throw new IllegalStateException("Word is not the current round head");
            }
            return new RoundHead(round, headPendingOrder);
        }
    }
    private boolean markWordLearnedIfNeeded(SQLiteDatabase db, long wordId,
                                            long now, String studyDate) {
        boolean rowExists;
        boolean alreadyLearned;
        try (Cursor cursor = db.query(
                CardFlowDatabaseHelper.TABLE_WORD_LEARNING,
                new String[]{CardFlowDatabaseHelper.COLUMN_LEARNED_AT},
                CardFlowDatabaseHelper.COLUMN_WORD_ID + " = ?",
                new String[]{String.valueOf(wordId)},
                null, null, null)) {
            rowExists = cursor.moveToFirst();
            alreadyLearned = rowExists && !cursor.isNull(0);
        }
        if (alreadyLearned) {
            return false;
        }

        ContentValues values = new ContentValues();
        values.put(CardFlowDatabaseHelper.COLUMN_LEARNED_AT, now);
        values.put(CardFlowDatabaseHelper.COLUMN_LEARNED_DATE, studyDate);
        if (!rowExists) {
            values.put(CardFlowDatabaseHelper.COLUMN_WORD_ID, wordId);
            values.put(CardFlowDatabaseHelper.COLUMN_WRONG_COUNT, 0);
            db.insertOrThrow(CardFlowDatabaseHelper.TABLE_WORD_LEARNING, null, values);
            return true;
        }

        int updated = db.update(
                CardFlowDatabaseHelper.TABLE_WORD_LEARNING,
                values,
                CardFlowDatabaseHelper.COLUMN_WORD_ID + " = ? AND "
                        + CardFlowDatabaseHelper.COLUMN_LEARNED_AT + " IS NULL",
                new String[]{String.valueOf(wordId)});
        if (updated != 1) {
            throw new IllegalStateException("Unable to mark word as learned");
        }
        return true;
    }

    private static void incrementDailyLearnedCount(SQLiteDatabase db, long bookId,
                                                   LocalDate studyDate) {
        db.execSQL("INSERT INTO " + CardFlowDatabaseHelper.TABLE_DAILY_BOOK_STATS + " ("
                        + CardFlowDatabaseHelper.COLUMN_BOOK_ID + ", "
                        + CardFlowDatabaseHelper.COLUMN_STUDY_DATE + ", "
                        + CardFlowDatabaseHelper.COLUMN_LEARNED_COUNT + ", "
                        + CardFlowDatabaseHelper.COLUMN_COMPLETED + ")"
                        + " VALUES (?, ?, 1, 0)"
                        + " ON CONFLICT(" + CardFlowDatabaseHelper.COLUMN_BOOK_ID + ", "
                        + CardFlowDatabaseHelper.COLUMN_STUDY_DATE + ") DO UPDATE SET "
                        + CardFlowDatabaseHelper.COLUMN_LEARNED_COUNT + " = "
                        + CardFlowDatabaseHelper.TABLE_DAILY_BOOK_STATS + "."
                        + CardFlowDatabaseHelper.COLUMN_LEARNED_COUNT + " + 1",
                new Object[]{bookId, studyDate.toString()});
    }

    private static void applyDailyCompletionIfEligible(SQLiteDatabase db, long bookId,
                                                        LocalDate studyDate, int dailyGoal,
                                                        int learnedCount, boolean bookFinished,
                                                        long now) {
        if (learnedCount <= 0
                || !DailyLearningCalculator.isDayCompleted(learnedCount, dailyGoal, bookFinished)) {
            return;
        }
        try (SQLiteStatement statement = db.compileStatement(
                "UPDATE " + CardFlowDatabaseHelper.TABLE_DAILY_BOOK_STATS
                        + " SET " + CardFlowDatabaseHelper.COLUMN_COMPLETED + " = 1, "
                        + CardFlowDatabaseHelper.COLUMN_GOAL_AT_COMPLETION + " = ?, "
                        + CardFlowDatabaseHelper.COLUMN_COMPLETED_AT + " = ?"
                        + " WHERE " + CardFlowDatabaseHelper.COLUMN_BOOK_ID + " = ?"
                        + " AND " + CardFlowDatabaseHelper.COLUMN_STUDY_DATE + " = ?"
                        + " AND " + CardFlowDatabaseHelper.COLUMN_COMPLETED + " = 0")) {
            statement.bindLong(1, dailyGoal);
            statement.bindLong(2, now);
            statement.bindLong(3, bookId);
            statement.bindString(4, studyDate.toString());
            statement.executeUpdateDelete();
        }
    }

    private static int queryDailyLearnedCount(SQLiteDatabase db, long bookId,
                                              String studyDate) {
        String sql = "SELECT " + CardFlowDatabaseHelper.COLUMN_LEARNED_COUNT
                + " FROM " + CardFlowDatabaseHelper.TABLE_DAILY_BOOK_STATS
                + " WHERE " + CardFlowDatabaseHelper.COLUMN_BOOK_ID + " = ? AND "
                + CardFlowDatabaseHelper.COLUMN_STUDY_DATE + " = ?";
        try (Cursor cursor = db.rawQuery(sql, new String[]{String.valueOf(bookId), studyDate})) {
            return cursor.moveToFirst() ? cursor.getInt(0) : 0;
        }
    }

    private static int countUnmasteredWords(SQLiteDatabase db, long bookId) {
        String sql = "SELECT COUNT(*)"
                + " FROM " + CardFlowDatabaseHelper.TABLE_WORDS + " w"
                + " LEFT JOIN " + CardFlowDatabaseHelper.TABLE_WORD_LEARNING + " wl ON wl."
                + CardFlowDatabaseHelper.COLUMN_WORD_ID + " = w."
                + CardFlowDatabaseHelper.COLUMN_ID
                + " WHERE w." + CardFlowDatabaseHelper.COLUMN_BOOK_ID + " = ? AND (wl."
                + CardFlowDatabaseHelper.COLUMN_WORD_ID + " IS NULL OR wl."
                + CardFlowDatabaseHelper.COLUMN_LEARNED_AT + " IS NULL)";
        try (Cursor cursor = db.rawQuery(sql, new String[]{String.valueOf(bookId)})) {
            return cursor.moveToFirst() ? cursor.getInt(0) : 0;
        }
    }
    private DailyBookStats getDailyBookStats(SQLiteDatabase db, long bookId, LocalDate studyDate) {
        DailyBookStats stats = loadDailyStats(db, bookId, studyDate);
        if (stats != null) {
            return stats;
        }
        return new DailyBookStats(bookId, studyDate, 0, false, null, null);
    }

    private DailyBookStats loadDailyStats(SQLiteDatabase db, long bookId, LocalDate studyDate) {
        String sql = "SELECT " + CardFlowDatabaseHelper.COLUMN_BOOK_ID + ", "
                + CardFlowDatabaseHelper.COLUMN_STUDY_DATE + ", "
                + CardFlowDatabaseHelper.COLUMN_LEARNED_COUNT + ", "
                + CardFlowDatabaseHelper.COLUMN_COMPLETED + ", "
                + CardFlowDatabaseHelper.COLUMN_GOAL_AT_COMPLETION + ", "
                + CardFlowDatabaseHelper.COLUMN_COMPLETED_AT
                + " FROM " + CardFlowDatabaseHelper.TABLE_DAILY_BOOK_STATS
                + " WHERE " + CardFlowDatabaseHelper.COLUMN_BOOK_ID + " = ? AND "
                + CardFlowDatabaseHelper.COLUMN_STUDY_DATE + " = ?";
        try (Cursor cursor = db.rawQuery(sql, new String[]{
                String.valueOf(bookId), studyDate.toString()})) {
            if (!cursor.moveToFirst()) {
                return null;
            }
            Integer goalAtCompletion = cursor.isNull(4) ? null : cursor.getInt(4);
            Long completedAt = cursor.isNull(5) ? null : cursor.getLong(5);
            return new DailyBookStats(
                    cursor.getLong(0),
                    parseDate(cursor.getString(1)),
                    cursor.getInt(2),
                    cursor.getInt(3) == 1,
                    goalAtCompletion,
                    completedAt);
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

    private static long queryLong(SQLiteDatabase db, String sql, String[] args) {
        try (Cursor cursor = db.rawQuery(sql, args)) {
            if (!cursor.moveToFirst()) {
                throw new IllegalStateException("Aggregate query returned no row");
            }
            return cursor.getLong(0);
        }
    }

    private static LocalDate parseDate(String value) {
        if (value == null) {
            throw new IllegalArgumentException("Date must not be null");
        }
        try {
            return LocalDate.parse(value);
        } catch (DateTimeParseException error) {
            throw new IllegalArgumentException("Date must use YYYY-MM-DD: " + value, error);
        }
    }

    private static void requirePositive(long value, String name) {
        if (value <= 0) {
            throw new IllegalArgumentException(name + " must be positive");
        }
    }

    private static final class RoundHead {
        final LearningRound round;
        final int pendingOrder;

        RoundHead(LearningRound round, int pendingOrder) {
            this.round = round;
            this.pendingOrder = pendingOrder;
        }
    }
}