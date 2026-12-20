package com.example.cardflow;

import android.content.Intent;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.util.Log;
import android.view.View;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

import com.google.android.material.button.MaterialButton;

import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class StudyActivity extends AppCompatActivity {

    public static final String EXTRA_BOOK_ID = "com.example.cardflow.extra.BOOK_ID";
    public static final String EXTRA_SESSION_ID = "com.example.cardflow.extra.SESSION_ID";

    private static final String TAG = "StudyActivity";

    private final ExecutorService databaseExecutor = Executors.newSingleThreadExecutor();
    private final Handler mainHandler = new Handler(Looper.getMainLooper());

    private TextView progressText;
    private TextView wordText;
    private View answerContainer;
    private TextView phoneticText;
    private TextView partOfSpeechText;
    private TextView meaningText;
    private MaterialButton showAnswerButton;
    private View ratingContainer;
    private MaterialButton unknownButton;
    private MaterialButton unclearButton;
    private MaterialButton knownButton;

    private StudySession session;
    private boolean answerRevealed;
    private boolean savingRating;
    private int operationRequestId;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_study);
        applyWindowInsets(findViewById(R.id.study_root));
        bindViews();
        setupListeners();
        loadSession();
    }

    @Override
    protected void onDestroy() {
        operationRequestId++;
        databaseExecutor.shutdownNow();
        mainHandler.removeCallbacksAndMessages(null);
        super.onDestroy();
    }

    private void applyWindowInsets(View root) {
        final int initialLeft = root.getPaddingLeft();
        final int initialTop = root.getPaddingTop();
        final int initialRight = root.getPaddingRight();
        final int initialBottom = root.getPaddingBottom();
        ViewCompat.setOnApplyWindowInsetsListener(root, (view, insets) -> {
            Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            view.setPadding(
                    initialLeft + systemBars.left,
                    initialTop + systemBars.top,
                    initialRight + systemBars.right,
                    initialBottom + systemBars.bottom);
            return insets;
        });
    }

    private void bindViews() {
        progressText = findViewById(R.id.study_progress);
        wordText = findViewById(R.id.study_word);
        answerContainer = findViewById(R.id.study_answer_container);
        phoneticText = findViewById(R.id.study_phonetic);
        partOfSpeechText = findViewById(R.id.study_part_of_speech);
        meaningText = findViewById(R.id.study_meaning);
        showAnswerButton = findViewById(R.id.show_answer_button);
        ratingContainer = findViewById(R.id.rating_container);
        unknownButton = findViewById(R.id.rating_unknown_button);
        unclearButton = findViewById(R.id.rating_unclear_button);
        knownButton = findViewById(R.id.rating_known_button);
    }

    private void setupListeners() {
        showAnswerButton.setOnClickListener(view -> revealAnswer());
        unknownButton.setOnClickListener(view -> submitRating(Rating.UNKNOWN));
        unclearButton.setOnClickListener(view -> submitRating(Rating.UNCLEAR));
        knownButton.setOnClickListener(view -> submitRating(Rating.KNOWN));
    }

    private void loadSession() {
        final long sessionId = getIntent().getLongExtra(EXTRA_SESSION_ID, -1L);
        if (sessionId <= 0) {
            showLoadFailure();
            return;
        }

        showLoading();
        final int requestId = ++operationRequestId;
        databaseExecutor.execute(() -> {
            try {
                StudySession loadedSession;
                CardFlowDatabaseHelper helper = new CardFlowDatabaseHelper(getApplicationContext());
                try {
                    loadedSession = helper.getSessionById(sessionId);
                } finally {
                    helper.close();
                }

                mainHandler.post(() -> {
                    if (requestId != operationRequestId || isFinishing() || isDestroyed()) {
                        return;
                    }
                    if (loadedSession == null || !loadedSession.isActive()) {
                        showLoadFailure();
                        return;
                    }
                    session = loadedSession;
                    renderCurrentCard();
                });
            } catch (Exception error) {
                Log.e(TAG, "Unable to load study session", error);
                mainHandler.post(() -> {
                    if (requestId == operationRequestId && !isFinishing() && !isDestroyed()) {
                        showLoadFailure();
                    }
                });
            }
        });
    }

    private void showLoading() {
        session = null;
        answerRevealed = false;
        savingRating = false;
        progressText.setText(R.string.study_loading);
        wordText.setText("");
        answerContainer.setVisibility(View.GONE);
        ratingContainer.setVisibility(View.GONE);
        showAnswerButton.setVisibility(View.GONE);
        setRatingButtonsEnabled(false);
    }

    private void renderCurrentCard() {
        Word word = session.getCurrentWord();
        if (word == null) {
            return;
        }

        answerRevealed = false;
        savingRating = false;
        progressText.setText(getString(
                R.string.study_progress_format,
                session.getCurrentNumber(),
                session.getTotalCount()));
        wordText.setText(word.getWord());
        phoneticText.setText(word.getPhonetic());
        partOfSpeechText.setText(word.getPartOfSpeech());
        meaningText.setText(word.getMeaning());

        answerContainer.setVisibility(View.GONE);
        showAnswerButton.setVisibility(View.VISIBLE);
        showAnswerButton.setEnabled(true);
        ratingContainer.setVisibility(View.GONE);
        setRatingButtonsEnabled(false);
    }

    private void revealAnswer() {
        if (session == null || !session.isActive() || answerRevealed || savingRating) {
            return;
        }

        answerRevealed = true;
        Word word = session.getCurrentWord();
        if (word == null) {
            return;
        }
        phoneticText.setVisibility(hasText(word.getPhonetic()) ? View.VISIBLE : View.GONE);
        partOfSpeechText.setVisibility(hasText(word.getPartOfSpeech()) ? View.VISIBLE : View.GONE);
        meaningText.setVisibility(View.VISIBLE);
        answerContainer.setVisibility(View.VISIBLE);
        showAnswerButton.setVisibility(View.GONE);
        ratingContainer.setVisibility(View.VISIBLE);
        setRatingButtonsEnabled(true);
    }

    private void submitRating(Rating rating) {
        if (session == null || !session.isActive() || savingRating || !answerRevealed) {
            return;
        }
        final Word expectedWord = session.getCurrentWord();
        if (expectedWord == null) {
            return;
        }

        savingRating = true;
        setRatingButtonsEnabled(false);
        final long sessionId = session.getId();
        final int expectedPosition = session.getCurrentIndex();
        final int requestId = ++operationRequestId;
        databaseExecutor.execute(() -> {
            try {
                StudySession updatedSession;
                CardFlowDatabaseHelper helper = new CardFlowDatabaseHelper(getApplicationContext());
                try {
                    updatedSession = helper.saveRating(
                            sessionId, expectedPosition, expectedWord.getId(), rating);
                } finally {
                    helper.close();
                }

                mainHandler.post(() -> {
                    if (requestId != operationRequestId || isFinishing() || isDestroyed()) {
                        return;
                    }
                    savingRating = false;
                    if (updatedSession == null) {
                        setRatingButtonsEnabled(true);
                        Toast.makeText(this, R.string.study_save_failed, Toast.LENGTH_SHORT).show();
                        return;
                    }
                    session = updatedSession;
                    if (session.isActive()) {
                        renderCurrentCard();
                    } else {
                        launchSummary();
                    }
                });
            } catch (Exception error) {
                Log.e(TAG, "Unable to save rating", error);
                mainHandler.post(() -> {
                    if (requestId != operationRequestId || isFinishing() || isDestroyed()) {
                        return;
                    }
                    savingRating = false;
                    setRatingButtonsEnabled(true);
                    Toast.makeText(this, R.string.study_save_failed, Toast.LENGTH_SHORT).show();
                });
            }
        });
    }

    private void launchSummary() {
        Intent intent = new Intent(this, SummaryActivity.class);
        intent.putExtra(SummaryActivity.EXTRA_TOTAL, session.getTotalCount());
        intent.putExtra(SummaryActivity.EXTRA_UNKNOWN, session.getUnknownCount());
        intent.putExtra(SummaryActivity.EXTRA_UNCLEAR, session.getUnclearCount());
        intent.putExtra(SummaryActivity.EXTRA_KNOWN, session.getKnownCount());
        startActivity(intent);
        finish();
    }

    private void setRatingButtonsEnabled(boolean enabled) {
        unknownButton.setEnabled(enabled);
        unclearButton.setEnabled(enabled);
        knownButton.setEnabled(enabled);
    }

    private void showLoadFailure() {
        Toast.makeText(this, R.string.study_load_failed, Toast.LENGTH_SHORT).show();
        finish();
    }

    private static boolean hasText(String value) {
        return value != null && !value.trim().isEmpty();
    }
}