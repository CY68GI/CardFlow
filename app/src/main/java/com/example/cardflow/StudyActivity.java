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

import java.time.LocalDate;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class StudyActivity extends AppCompatActivity {

    public static final String EXTRA_BOOK_ID = "com.example.cardflow.extra.BOOK_ID";

    private static final String TAG = "StudyActivity";

    private enum UiState {
        LOADING,
        FRONT,
        KNOWN_REVIEW,
        UNKNOWN_REVIEW,
        SAVING
    }

    private final ExecutorService databaseExecutor = Executors.newSingleThreadExecutor();
    private final Handler mainHandler = new Handler(Looper.getMainLooper());

    private AppPreferences appPreferences;
    private TextView progressText;
    private TextView wordText;
    private TextView phoneticText;
    private View answerContainer;
    private TextView partOfSpeechText;
    private TextView meaningText;
    private View frontActions;
    private View knownActions;
    private View unknownActions;
    private MaterialButton knownButton;
    private MaterialButton unknownButton;
    private MaterialButton confirmKnownButton;
    private MaterialButton mistookButton;
    private MaterialButton nextWordButton;

    private RoundSnapshot snapshot;
    private UiState state = UiState.LOADING;
    private UiState stateBeforeSaving = UiState.LOADING;
    private int operationRequestId;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_study);
        applyWindowInsets(findViewById(R.id.study_root));

        appPreferences = AppPreferences.from(this);
        bindViews();
        setupListeners();
        loadRound();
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
        phoneticText = findViewById(R.id.study_phonetic);
        answerContainer = findViewById(R.id.study_answer_container);
        partOfSpeechText = findViewById(R.id.study_part_of_speech);
        meaningText = findViewById(R.id.study_meaning);
        frontActions = findViewById(R.id.study_front_actions);
        knownActions = findViewById(R.id.study_known_actions);
        unknownActions = findViewById(R.id.study_unknown_actions);
        knownButton = findViewById(R.id.study_known_button);
        unknownButton = findViewById(R.id.study_unknown_button);
        confirmKnownButton = findViewById(R.id.study_confirm_known_button);
        mistookButton = findViewById(R.id.study_mistook_button);
        nextWordButton = findViewById(R.id.study_next_word_button);
    }

    private void setupListeners() {
        knownButton.setOnClickListener(view -> showKnownReview());
        unknownButton.setOnClickListener(view -> showUnknownReview());
        confirmKnownButton.setOnClickListener(view -> submitConfirmKnown());
        mistookButton.setOnClickListener(view -> submitMistake());
        nextWordButton.setOnClickListener(view -> submitMistake());
    }

    private void loadRound() {
        final long bookId = getIntent().getLongExtra(EXTRA_BOOK_ID, -1L);
        if (bookId <= 0) {
            showLoadFailure();
            return;
        }

        showLoading();
        final int dailyGoal = appPreferences.getDailyGoal();
        final int requestId = ++operationRequestId;
        databaseExecutor.execute(() -> {
            try {
                LearningRound activeRound;
                RoundSnapshot loadedSnapshot = null;
                LearningRepository repository = new LearningRepository(getApplicationContext());
                try {
                    activeRound = repository.getOrCreateActiveRound(bookId, dailyGoal);
                    if (activeRound != null) {
                        loadedSnapshot = repository.getRoundSnapshot(activeRound.getId());
                    }
                } finally {
                    repository.close();
                }

                final RoundSnapshot resultSnapshot = loadedSnapshot;
                mainHandler.post(() -> {
                    if (!isCurrentRequest(requestId)) {
                        return;
                    }
                    if (resultSnapshot == null || resultSnapshot.getItems().isEmpty()) {
                        showLoadFailure();
                        return;
                    }
                    snapshot = resultSnapshot;
                    if (snapshot.getRound().isCompleted() || snapshot.getCurrentItem() == null) {
                        launchRoundComplete(snapshot.getRound().getId());
                    } else {
                        renderFront();
                    }
                });
            } catch (Exception error) {
                Log.e(TAG, "Unable to load learning round", error);
                mainHandler.post(() -> {
                    if (isCurrentRequest(requestId)) {
                        showLoadFailure();
                    }
                });
            }
        });
    }

    private void showLoading() {
        snapshot = null;
        state = UiState.LOADING;
        progressText.setText(R.string.study_loading);
        wordText.setText("");
        phoneticText.setText("");
        phoneticText.setVisibility(View.GONE);
        partOfSpeechText.setText("");
        partOfSpeechText.setVisibility(View.GONE);
        meaningText.setText("");
        answerContainer.setVisibility(View.GONE);
        frontActions.setVisibility(View.GONE);
        knownActions.setVisibility(View.GONE);
        unknownActions.setVisibility(View.GONE);
        setAllButtonsEnabled(false);
    }
    private void renderFront() {
        LearningRoundItem current = currentItem();
        if (current == null) {
            if (snapshot != null && snapshot.getRound().isCompleted()) {
                launchRoundComplete(snapshot.getRound().getId());
            } else {
                showLoadFailure();
            }
            return;
        }

        state = UiState.FRONT;
        Word word = current.getWord();
        progressText.setText(getString(
                R.string.study_remaining_format,
                snapshot.getRound().getPendingCount(),
                snapshot.getRound().getInitialCount()));
        wordText.setText(word.getWord());
        phoneticText.setText(word.getPhonetic());
        phoneticText.setVisibility(hasText(word.getPhonetic()) ? View.VISIBLE : View.GONE);
        partOfSpeechText.setText(word.getPartOfSpeech());
        partOfSpeechText.setVisibility(hasText(word.getPartOfSpeech()) ? View.VISIBLE : View.GONE);
        meaningText.setText(word.getMeaning());

        answerContainer.setVisibility(View.GONE);
        frontActions.setVisibility(View.VISIBLE);
        knownActions.setVisibility(View.GONE);
        unknownActions.setVisibility(View.GONE);
        setAllButtonsEnabled(true);
    }

    private void showKnownReview() {
        if (state != UiState.FRONT || currentItem() == null) {
            return;
        }
        state = UiState.KNOWN_REVIEW;
        showReviewControls(UiState.KNOWN_REVIEW);
    }

    private void showUnknownReview() {
        if (state != UiState.FRONT || currentItem() == null) {
            return;
        }
        state = UiState.UNKNOWN_REVIEW;
        showReviewControls(UiState.UNKNOWN_REVIEW);
    }

    private void showReviewControls(UiState reviewState) {
        answerContainer.setVisibility(View.VISIBLE);
        frontActions.setVisibility(View.GONE);
        knownActions.setVisibility(reviewState == UiState.KNOWN_REVIEW
                ? View.VISIBLE : View.GONE);
        unknownActions.setVisibility(reviewState == UiState.UNKNOWN_REVIEW
                ? View.VISIBLE : View.GONE);
        setAllButtonsEnabled(true);
    }

    private void submitConfirmKnown() {
        if (state != UiState.KNOWN_REVIEW) {
            return;
        }
        LearningRoundItem current = currentItem();
        if (current == null) {
            return;
        }

        final long roundId = snapshot.getRound().getId();
        final long wordId = current.getWordId();
        final String today = LocalDate.now().toString();
        final int dailyGoal = appPreferences.getDailyGoal();
        beginSaving();
        final int requestId = ++operationRequestId;
        databaseExecutor.execute(() -> {
            try {
                RoundSnapshot updated;
                LearningRepository repository = new LearningRepository(getApplicationContext());
                try {
                    updated = repository.confirmKnown(roundId, wordId, today, dailyGoal);
                } finally {
                    repository.close();
                }
                mainHandler.post(() -> {
                    if (isCurrentRequest(requestId)) {
                        applyUpdatedSnapshot(updated);
                    }
                });
            } catch (Exception error) {
                Log.e(TAG, "Unable to confirm known word", error);
                mainHandler.post(() -> {
                    if (isCurrentRequest(requestId)) {
                        handleSaveFailure();
                    }
                });
            }
        });
    }

    private void submitMistake() {
        if (state != UiState.KNOWN_REVIEW && state != UiState.UNKNOWN_REVIEW) {
            return;
        }
        LearningRoundItem current = currentItem();
        if (current == null) {
            return;
        }

        final long roundId = snapshot.getRound().getId();
        final long wordId = current.getWordId();
        beginSaving();
        final int requestId = ++operationRequestId;
        databaseExecutor.execute(() -> {
            try {
                RoundSnapshot updated;
                LearningRepository repository = new LearningRepository(getApplicationContext());
                try {
                    updated = repository.recordMistake(roundId, wordId);
                } finally {
                    repository.close();
                }
                mainHandler.post(() -> {
                    if (isCurrentRequest(requestId)) {
                        applyUpdatedSnapshot(updated);
                    }
                });
            } catch (Exception error) {
                Log.e(TAG, "Unable to record mistake", error);
                mainHandler.post(() -> {
                    if (isCurrentRequest(requestId)) {
                        handleSaveFailure();
                    }
                });
            }
        });
    }

    private void beginSaving() {
        stateBeforeSaving = state;
        state = UiState.SAVING;
        setAllButtonsEnabled(false);
    }

    private void applyUpdatedSnapshot(RoundSnapshot updated) {
        if (updated == null) {
            handleSaveFailure();
            return;
        }
        snapshot = updated;
        if (updated.getRound().isCompleted() || updated.getCurrentItem() == null) {
            if (updated.getRound().isCompleted()) {
                launchRoundComplete(updated.getRound().getId());
            } else {
                handleSaveFailure();
            }
            return;
        }
        renderFront();
    }

    private void handleSaveFailure() {
        state = stateBeforeSaving;
        showReviewControls(state);
        Toast.makeText(this, R.string.study_save_failed, Toast.LENGTH_SHORT).show();
    }

    private void launchRoundComplete(long roundId) {
        Intent intent = new Intent(this, RoundCompleteActivity.class);
        intent.putExtra(RoundCompleteActivity.EXTRA_ROUND_ID, roundId);
        startActivity(intent);
        finish();
    }

    private void showLoadFailure() {
        Toast.makeText(this, R.string.study_load_failed, Toast.LENGTH_SHORT).show();
        finish();
    }

    private boolean isCurrentRequest(int requestId) {
        return requestId == operationRequestId
                && !isFinishing()
                && !isDestroyed();
    }

    private LearningRoundItem currentItem() {
        return snapshot == null ? null : snapshot.getCurrentItem();
    }

    private void setAllButtonsEnabled(boolean enabled) {
        knownButton.setEnabled(enabled);
        unknownButton.setEnabled(enabled);
        confirmKnownButton.setEnabled(enabled);
        mistookButton.setEnabled(enabled);
        nextWordButton.setEnabled(enabled);
    }

    private static boolean hasText(String value) {
        return value != null && !value.trim().isEmpty();
    }
}