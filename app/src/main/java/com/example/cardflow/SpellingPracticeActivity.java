package com.example.cardflow;

import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.util.Log;
import android.view.View;
import android.view.inputmethod.EditorInfo;
import android.view.inputmethod.InputMethodManager;
import android.widget.EditText;
import android.widget.ListView;
import android.widget.TextView;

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

public class SpellingPracticeActivity extends AppCompatActivity {

    public static final String EXTRA_BOOK_ID = "com.example.cardflow.extra.SPELLING_BOOK_ID";

    private static final String TAG = "SpellingPracticeActivity";

    private enum UiState {
        LOADING,
        QUESTION,
        SAVING,
        CORRECT_FEEDBACK,
        WRONG_FEEDBACK,
        COMPLETE,
        EMPTY,
        ERROR,
        SAVE_ERROR
    }

    private final ExecutorService databaseExecutor = Executors.newSingleThreadExecutor();
    private final Handler mainHandler = new Handler(Looper.getMainLooper());

    private TextView progressText;
    private View loadingContainer;
    private TextView statusText;
    private View questionContainer;
    private TextView partOfSpeechText;
    private TextView meaningText;
    private EditText input;
    private TextView errorText;
    private MaterialButton checkButton;
    private View feedbackContainer;
    private TextView feedbackTitleText;
    private TextView feedbackWordText;
    private TextView feedbackMeaningText;
    private MaterialButton nextButton;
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
        setContentView(R.layout.activity_spelling_practice);
        applyWindowInsets(findViewById(R.id.spelling_root));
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
        progressText = findViewById(R.id.spelling_progress_text);
        loadingContainer = findViewById(R.id.spelling_loading_container);
        statusText = findViewById(R.id.spelling_status_text);
        questionContainer = findViewById(R.id.spelling_question_container);
        partOfSpeechText = findViewById(R.id.spelling_part_of_speech_text);
        meaningText = findViewById(R.id.spelling_meaning_text);
        input = findViewById(R.id.spelling_input);
        errorText = findViewById(R.id.spelling_error_text);
        checkButton = findViewById(R.id.spelling_check_button);
        feedbackContainer = findViewById(R.id.spelling_feedback_container);
        feedbackTitleText = findViewById(R.id.spelling_feedback_title_text);
        feedbackWordText = findViewById(R.id.spelling_feedback_word_text);
        feedbackMeaningText = findViewById(R.id.spelling_feedback_meaning_text);
        nextButton = findViewById(R.id.spelling_next_button);
        completeContainer = findViewById(R.id.spelling_complete_container);
        completeList = findViewById(R.id.spelling_complete_list);
        retryButton = findViewById(R.id.spelling_retry_button);
        backButton = findViewById(R.id.spelling_back_button);
        completeAdapter = new WordSummaryAdapter(this);
        completeList.setAdapter(completeAdapter);
    }

    private void setupListeners() {
        checkButton.setOnClickListener(view -> submitCheck());
        input.setOnEditorActionListener((view, actionId, event) -> {
            if (actionId == EditorInfo.IME_ACTION_DONE) {
                submitCheck();
                return true;
            }
            return false;
        });
        nextButton.setOnClickListener(view -> advanceAfterFeedback());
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
                    candidates = repository.getSpellingCandidates(bookId, dailyGoal);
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
                Log.e(TAG, "Unable to load spelling candidates", error);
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
        renderQuestion();
    }

    private void showLoading() {
        state = UiState.LOADING;
        progressText.setText("");
        loadingContainer.setVisibility(View.VISIBLE);
        statusText.setText(R.string.spelling_loading);
        questionContainer.setVisibility(View.GONE);
        feedbackContainer.setVisibility(View.GONE);
        completeContainer.setVisibility(View.GONE);
        retryButton.setVisibility(View.GONE);
        backButton.setVisibility(View.GONE);
    }

    private void showEmpty() {
        state = UiState.EMPTY;
        progressText.setText("");
        loadingContainer.setVisibility(View.VISIBLE);
        statusText.setText(R.string.spelling_empty);
        questionContainer.setVisibility(View.GONE);
        feedbackContainer.setVisibility(View.GONE);
        completeContainer.setVisibility(View.GONE);
        retryButton.setVisibility(View.GONE);
        backButton.setVisibility(View.VISIBLE);
    }

    private void showError() {
        state = UiState.ERROR;
        progressText.setText("");
        loadingContainer.setVisibility(View.VISIBLE);
        statusText.setText(R.string.spelling_load_failed);
        questionContainer.setVisibility(View.GONE);
        feedbackContainer.setVisibility(View.GONE);
        completeContainer.setVisibility(View.GONE);
        retryButton.setVisibility(View.VISIBLE);
        backButton.setVisibility(View.VISIBLE);
    }

    private void renderQuestion() {
        LearningQueueEntry current = queue == null ? null : queue.getCurrentEntry();
        Word word = current == null ? null : wordsById.get(current.getWordId());
        if (word == null) {
            showError();
            return;
        }
        state = UiState.QUESTION;
        progressText.setText(getString(
                R.string.spelling_progress_format,
                queue.getPendingCount(), initialWords.size()));
        partOfSpeechText.setText(word.getPartOfSpeech());
        partOfSpeechText.setVisibility(hasText(word.getPartOfSpeech())
                ? View.VISIBLE : View.GONE);
        meaningText.setText(word.getMeaning());
        input.setText("");
        input.setEnabled(true);
        errorText.setText("");
        errorText.setVisibility(View.GONE);
        checkButton.setEnabled(true);
        loadingContainer.setVisibility(View.GONE);
        feedbackContainer.setVisibility(View.GONE);
        completeContainer.setVisibility(View.GONE);
        questionContainer.setVisibility(View.VISIBLE);
        retryButton.setVisibility(View.GONE);
        backButton.setVisibility(View.GONE);
    }

    private void submitCheck() {
        if (state != UiState.QUESTION && state != UiState.SAVE_ERROR) {
            return;
        }
        String rawInput = input.getText().toString();
        if (SpellingAnswerChecker.isBlank(rawInput)) {
            state = UiState.QUESTION;
            errorText.setText(R.string.spelling_blank);
            errorText.setVisibility(View.VISIBLE);
            input.setEnabled(true);
            checkButton.setEnabled(true);
            return;
        }
        LearningQueueEntry current = queue == null ? null : queue.getCurrentEntry();
        Word word = current == null ? null : wordsById.get(current.getWordId());
        if (word == null || current == null) {
            showError();
            return;
        }
        final long wordId = current.getWordId();
        if (SpellingAnswerChecker.isCorrect(rawInput, word.getWord())) {
            if (!queue.confirmKnown(wordId)) {
                return;
            }
            hideKeyboard();
            state = UiState.CORRECT_FEEDBACK;
            showCorrectFeedback(word);
            return;
        }

        final int requestId = ++operationRequestId;
        state = UiState.SAVING;
        input.setEnabled(false);
        checkButton.setEnabled(false);
        errorText.setVisibility(View.GONE);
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
                    state = UiState.WRONG_FEEDBACK;
                    showWrongFeedback(word);
                });
            } catch (Exception error) {
                Log.e(TAG, "Unable to save spelling mistake", error);
                mainHandler.post(() -> {
                    if (isCurrentOperation(requestId)) {
                        handleSaveFailure();
                    }
                });
            }
        });
    }

    private void showCorrectFeedback(Word word) {
        progressText.setText(getString(
                R.string.spelling_progress_format,
                queue.getPendingCount(), initialWords.size()));
        questionContainer.setVisibility(View.GONE);
        feedbackContainer.setVisibility(View.VISIBLE);
        feedbackTitleText.setText(R.string.spelling_correct);
        feedbackWordText.setText(word.getWord());
        feedbackWordText.setVisibility(View.VISIBLE);
        feedbackMeaningText.setText(word.getMeaning());
        nextButton.setEnabled(true);
    }

    private void showWrongFeedback(Word word) {
        progressText.setText(getString(
                R.string.spelling_progress_format,
                queue.getPendingCount(), initialWords.size()));
        questionContainer.setVisibility(View.GONE);
        feedbackContainer.setVisibility(View.VISIBLE);
        feedbackTitleText.setText(getString(R.string.spelling_wrong_format, word.getWord()));
        feedbackWordText.setText("");
        feedbackWordText.setVisibility(View.GONE);
        feedbackMeaningText.setText(word.getMeaning());
        nextButton.setEnabled(true);
    }

    private void advanceAfterFeedback() {
        if (state != UiState.CORRECT_FEEDBACK && state != UiState.WRONG_FEEDBACK) {
            return;
        }
        if (queue == null) {
            showError();
            return;
        }
        if (queue.isFinished()) {
            showComplete();
        } else {
            renderQuestion();
        }
    }

    private void handleSaveFailure() {
        if (state != UiState.SAVING) {
            return;
        }
        state = UiState.SAVE_ERROR;
        input.setEnabled(true);
        checkButton.setEnabled(true);
        errorText.setText(R.string.spelling_save_failed);
        errorText.setVisibility(View.VISIBLE);
        questionContainer.setVisibility(View.VISIBLE);
        feedbackContainer.setVisibility(View.GONE);
    }

    private void showComplete() {
        state = UiState.COMPLETE;
        progressText.setText(getString(
                R.string.spelling_progress_format, 0, initialWords.size()));
        loadingContainer.setVisibility(View.GONE);
        questionContainer.setVisibility(View.GONE);
        feedbackContainer.setVisibility(View.GONE);
        completeAdapter.setItems(initialWords);
        completeContainer.setVisibility(View.VISIBLE);
        retryButton.setVisibility(View.GONE);
        backButton.setVisibility(View.VISIBLE);
    }

    private void hideKeyboard() {
        InputMethodManager manager = (InputMethodManager) getSystemService(INPUT_METHOD_SERVICE);
        if (manager != null) {
            manager.hideSoftInputFromWindow(input.getWindowToken(), 0);
        }
    }

    private boolean isCurrentOperation(int requestId) {
        return requestId == operationRequestId && !isFinishing() && !isDestroyed();
    }

    private static boolean hasText(String value) {
        return value != null && !value.trim().isEmpty();
    }
}
