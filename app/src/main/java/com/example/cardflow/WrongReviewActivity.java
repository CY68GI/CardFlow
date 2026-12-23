package com.example.cardflow;

import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.util.Log;
import android.view.View;
import android.widget.ListView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

import com.google.android.material.button.MaterialButton;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class WrongReviewActivity extends AppCompatActivity {

    public static final String EXTRA_BOOK_ID = "com.example.cardflow.extra.WRONG_REVIEW_BOOK_ID";

    private static final String TAG = "WrongReviewActivity";

    private enum UiState {
        LOADING,
        FRONT,
        REVEALED,
        SAVING,
        COMPLETE,
        EMPTY,
        ERROR
    }

    private final ExecutorService databaseExecutor = Executors.newSingleThreadExecutor();
    private final Handler mainHandler = new Handler(Looper.getMainLooper());

    private TextView progressText;
    private View loadingContainer;
    private TextView statusText;
    private View cardContainer;
    private TextView wordText;
    private TextView phoneticText;
    private TextView partOfSpeechText;
    private TextView meaningText;
    private View frontActions;
    private View answerActions;
    private MaterialButton revealButton;
    private MaterialButton forgotButton;
    private MaterialButton rememberedButton;
    private View completeContainer;
    private ListView completeList;
    private MaterialButton retryButton;
    private MaterialButton backButton;

    private WordSummaryAdapter completeAdapter;
    private UiState state = UiState.LOADING;
    private MasteryQueue queue;
    private List<Word> initialWords = Collections.emptyList();
    private Map<Long, Word> wordsById = Collections.emptyMap();
    private int operationRequestId;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_wrong_review);
        applyWindowInsets(findViewById(R.id.wrong_review_root));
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
        progressText = findViewById(R.id.wrong_review_progress_text);
        loadingContainer = findViewById(R.id.wrong_review_loading_container);
        statusText = findViewById(R.id.wrong_review_status_text);
        cardContainer = findViewById(R.id.wrong_review_card_container);
        wordText = findViewById(R.id.wrong_review_word_text);
        phoneticText = findViewById(R.id.wrong_review_phonetic_text);
        partOfSpeechText = findViewById(R.id.wrong_review_part_of_speech_text);
        meaningText = findViewById(R.id.wrong_review_meaning_text);
        frontActions = findViewById(R.id.wrong_review_front_actions);
        answerActions = findViewById(R.id.wrong_review_answer_actions);
        revealButton = findViewById(R.id.wrong_review_reveal_button);
        forgotButton = findViewById(R.id.wrong_review_forgot_button);
        rememberedButton = findViewById(R.id.wrong_review_remembered_button);
        completeContainer = findViewById(R.id.wrong_review_complete_container);
        completeList = findViewById(R.id.wrong_review_complete_list);
        retryButton = findViewById(R.id.wrong_review_retry_button);
        backButton = findViewById(R.id.wrong_review_back_button);
        completeAdapter = new WordSummaryAdapter(this);
        completeList.setAdapter(completeAdapter);
    }

    private void setupListeners() {
        revealButton.setOnClickListener(view -> revealCurrentWord());
        forgotButton.setOnClickListener(view -> submitForgot());
        rememberedButton.setOnClickListener(view -> rememberCurrentWord());
        retryButton.setOnClickListener(view -> loadRound());
        backButton.setOnClickListener(view -> finish());
    }

    private void loadRound() {
        final long bookId = getIntent().getLongExtra(EXTRA_BOOK_ID, -1L);
        if (bookId <= 0) {
            showError();
            return;
        }
        final int dailyGoal = AppPreferences.from(this).getDailyGoal();
        final int requestId = ++operationRequestId;
        showLoading();
        databaseExecutor.execute(() -> {
            try {
                List<WrongReviewCandidate> candidates;
                try (PracticeRepository repository =
                             new PracticeRepository(getApplicationContext())) {
                    candidates = repository.getWrongReviewCandidates(bookId, dailyGoal);
                }
                mainHandler.post(() -> {
                    if (!isCurrentOperation(requestId)) {
                        return;
                    }
                    if (candidates.isEmpty()) {
                        showEmpty();
                    } else {
                        applyCandidates(candidates);
                    }
                });
            } catch (Exception error) {
                Log.e(TAG, "Unable to load wrong review candidates", error);
                mainHandler.post(() -> {
                    if (isCurrentOperation(requestId)) {
                        showError();
                    }
                });
            }
        });
    }

    private void applyCandidates(List<WrongReviewCandidate> candidates) {
        Map<Long, Word> loadedWords = new LinkedHashMap<>();
        List<Word> loadedInitial = new ArrayList<>();
        for (WrongReviewCandidate candidate : candidates) {
            Word word = candidate.getWord();
            if (!loadedWords.containsKey(word.getId())) {
                loadedWords.put(word.getId(), word);
                loadedInitial.add(word);
            }
        }
        wordsById = Collections.unmodifiableMap(loadedWords);
        initialWords = Collections.unmodifiableList(loadedInitial);
        queue = MasteryQueue.fromInitialSelection(initialWords);
        renderFront();
    }

    private void showLoading() {
        state = UiState.LOADING;
        progressText.setText("");
        loadingContainer.setVisibility(View.VISIBLE);
        statusText.setText(R.string.wrong_review_loading);
        cardContainer.setVisibility(View.GONE);
        completeContainer.setVisibility(View.GONE);
        retryButton.setVisibility(View.GONE);
        backButton.setVisibility(View.GONE);
    }

    private void showEmpty() {
        state = UiState.EMPTY;
        progressText.setText("");
        loadingContainer.setVisibility(View.VISIBLE);
        statusText.setText(R.string.wrong_review_empty);
        cardContainer.setVisibility(View.GONE);
        completeContainer.setVisibility(View.GONE);
        retryButton.setVisibility(View.GONE);
        backButton.setVisibility(View.VISIBLE);
    }

    private void showError() {
        state = UiState.ERROR;
        progressText.setText("");
        loadingContainer.setVisibility(View.VISIBLE);
        statusText.setText(R.string.wrong_review_load_failed);
        cardContainer.setVisibility(View.GONE);
        completeContainer.setVisibility(View.GONE);
        retryButton.setVisibility(View.VISIBLE);
        backButton.setVisibility(View.VISIBLE);
    }

    private void renderFront() {
        LearningQueueEntry current = queue == null ? null : queue.getCurrentEntry();
        Word word = current == null ? null : wordsById.get(current.getWordId());
        if (word == null) {
            showError();
            return;
        }
        state = UiState.FRONT;
        progressText.setText(getString(
                R.string.wrong_review_progress_format,
                queue.getPendingCount(), initialWords.size()));
        wordText.setText(word.getWord());
        phoneticText.setText(word.getPhonetic());
        phoneticText.setVisibility(hasText(word.getPhonetic()) ? View.VISIBLE : View.GONE);
        partOfSpeechText.setText("");
        partOfSpeechText.setVisibility(View.GONE);
        meaningText.setText("");
        meaningText.setVisibility(View.GONE);
        loadingContainer.setVisibility(View.GONE);
        completeContainer.setVisibility(View.GONE);
        cardContainer.setVisibility(View.VISIBLE);
        frontActions.setVisibility(View.VISIBLE);
        answerActions.setVisibility(View.GONE);
        setAnswerButtonsEnabled(true);
        revealButton.setEnabled(true);
        retryButton.setVisibility(View.GONE);
        backButton.setVisibility(View.GONE);
    }

    private void revealCurrentWord() {
        if (state != UiState.FRONT) {
            return;
        }
        Word word = currentWord();
        if (word == null) {
            showError();
            return;
        }
        state = UiState.REVEALED;
        partOfSpeechText.setText(word.getPartOfSpeech());
        partOfSpeechText.setVisibility(hasText(word.getPartOfSpeech())
                ? View.VISIBLE : View.GONE);
        meaningText.setText(word.getMeaning());
        meaningText.setVisibility(View.VISIBLE);
        frontActions.setVisibility(View.GONE);
        answerActions.setVisibility(View.VISIBLE);
        setAnswerButtonsEnabled(true);
    }

    private void rememberCurrentWord() {
        if (state != UiState.REVEALED || queue == null) {
            return;
        }
        LearningQueueEntry current = queue.getCurrentEntry();
        if (current == null || !queue.confirmKnown(current.getWordId())) {
            return;
        }
        if (queue.isFinished()) {
            showComplete();
        } else {
            renderFront();
        }
    }

    private void submitForgot() {
        if (state != UiState.REVEALED || queue == null) {
            return;
        }
        LearningQueueEntry current = queue.getCurrentEntry();
        if (current == null) {
            return;
        }
        final long wordId = current.getWordId();
        final int requestId = ++operationRequestId;
        state = UiState.SAVING;
        setAnswerButtonsEnabled(false);
        databaseExecutor.execute(() -> {
            try {
                try (PracticeRepository repository =
                             new PracticeRepository(getApplicationContext())) {
                    repository.recordWrongReviewMistake(wordId);
                }
                mainHandler.post(() -> {
                    if (!isCurrentOperation(requestId) || state != UiState.SAVING) {
                        return;
                    }
                    LearningQueueEntry stillCurrent = queue == null
                            ? null : queue.getCurrentEntry();
                    if (stillCurrent == null || stillCurrent.getWordId() != wordId
                            || !queue.recordMistake(wordId)) {
                        handleSaveFailure();
                        return;
                    }
                    renderFront();
                });
            } catch (Exception error) {
                Log.e(TAG, "Unable to save wrong review mistake", error);
                mainHandler.post(() -> {
                    if (isCurrentOperation(requestId)) {
                        handleSaveFailure();
                    }
                });
            }
        });
    }

    private void handleSaveFailure() {
        if (state != UiState.SAVING) {
            return;
        }
        state = UiState.REVEALED;
        setAnswerButtonsEnabled(true);
        Toast.makeText(this, R.string.wrong_review_save_failed, Toast.LENGTH_SHORT).show();
    }

    private void showComplete() {
        state = UiState.COMPLETE;
        progressText.setText(getString(
                R.string.wrong_review_progress_format, 0, initialWords.size()));
        loadingContainer.setVisibility(View.GONE);
        cardContainer.setVisibility(View.GONE);
        completeAdapter.setItems(initialWords);
        completeContainer.setVisibility(View.VISIBLE);
        retryButton.setVisibility(View.GONE);
        backButton.setVisibility(View.VISIBLE);
    }

    private void setAnswerButtonsEnabled(boolean enabled) {
        forgotButton.setEnabled(enabled);
        rememberedButton.setEnabled(enabled);
    }

    private Word currentWord() {
        LearningQueueEntry current = queue == null ? null : queue.getCurrentEntry();
        return current == null ? null : wordsById.get(current.getWordId());
    }

    private boolean isCurrentOperation(int requestId) {
        return requestId == operationRequestId && !isFinishing() && !isDestroyed();
    }

    private static boolean hasText(String value) {
        return value != null && !value.trim().isEmpty();
    }
}
