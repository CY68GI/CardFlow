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

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class StudyActivity extends AppCompatActivity {

    public static final String EXTRA_BOOK_ID = "com.example.cardflow.extra.BOOK_ID";
    public static final String EXTRA_WORD_IDS = "com.example.cardflow.extra.WORD_IDS";

    private static final String TAG = "StudyActivity";

    private final ExecutorService loadExecutor = Executors.newSingleThreadExecutor();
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

    private StudyRound studyRound;
    private int loadRequestId;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_study);
        applyWindowInsets(findViewById(R.id.study_root));
        bindViews();
        setupListeners();
        loadRound();
    }

    @Override
    protected void onDestroy() {
        loadRequestId++;
        loadExecutor.shutdownNow();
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

    private void loadRound() {
        final long[] wordIds = getIntent().getLongArrayExtra(EXTRA_WORD_IDS);
        if (wordIds == null || wordIds.length == 0) {
            showLoadFailure();
            return;
        }

        showLoading();
        final int requestId = ++loadRequestId;
        loadExecutor.execute(() -> {
            try {
                List<Word> loadedWords = new ArrayList<>();
                CardFlowDatabaseHelper helper = new CardFlowDatabaseHelper(getApplicationContext());
                try {
                    for (long wordId : wordIds) {
                        Word word = helper.getWordById(wordId);
                        if (word != null) {
                            loadedWords.add(word);
                        }
                    }
                } finally {
                    helper.close();
                }

                mainHandler.post(() -> {
                    if (requestId != loadRequestId || isFinishing() || isDestroyed()) {
                        return;
                    }
                    if (loadedWords.size() != wordIds.length || loadedWords.isEmpty()) {
                        showLoadFailure();
                        return;
                    }
                    studyRound = new StudyRound(loadedWords);
                    renderCurrentCard();
                });
            } catch (Exception error) {
                Log.e(TAG, "Unable to load study words", error);
                mainHandler.post(() -> {
                    if (requestId == loadRequestId && !isFinishing() && !isDestroyed()) {
                        showLoadFailure();
                    }
                });
            }
        });
    }

    private void showLoading() {
        progressText.setText(R.string.study_loading);
        wordText.setText("");
        answerContainer.setVisibility(View.GONE);
        ratingContainer.setVisibility(View.GONE);
        showAnswerButton.setVisibility(View.GONE);
        setRatingButtonsEnabled(false);
    }

    private void renderCurrentCard() {
        Word word = studyRound.getCurrentWord();
        if (word == null) {
            return;
        }

        progressText.setText(getString(
                R.string.study_progress_format,
                studyRound.getCurrentNumber(),
                studyRound.getTotal()));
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
        if (studyRound == null || studyRound.isFinished() || studyRound.isAnswerRevealed()) {
            return;
        }

        studyRound.revealAnswer();
        Word word = studyRound.getCurrentWord();
        phoneticText.setVisibility(hasText(word.getPhonetic()) ? View.VISIBLE : View.GONE);
        partOfSpeechText.setVisibility(hasText(word.getPartOfSpeech()) ? View.VISIBLE : View.GONE);
        meaningText.setVisibility(View.VISIBLE);
        answerContainer.setVisibility(View.VISIBLE);
        showAnswerButton.setVisibility(View.GONE);
        ratingContainer.setVisibility(View.VISIBLE);
        setRatingButtonsEnabled(true);
    }

    private void submitRating(Rating rating) {
        if (studyRound == null || studyRound.isFinished() || !studyRound.isAnswerRevealed()) {
            return;
        }

        setRatingButtonsEnabled(false);
        if (!studyRound.recordRating(rating)) {
            setRatingButtonsEnabled(true);
            return;
        }

        if (studyRound.isFinished()) {
            launchSummary();
        } else {
            renderCurrentCard();
        }
    }

    private void launchSummary() {
        Intent intent = new Intent(this, SummaryActivity.class);
        intent.putExtra(SummaryActivity.EXTRA_TOTAL, studyRound.getTotal());
        intent.putExtra(SummaryActivity.EXTRA_UNKNOWN, studyRound.getUnknownCount());
        intent.putExtra(SummaryActivity.EXTRA_UNCLEAR, studyRound.getUnclearCount());
        intent.putExtra(SummaryActivity.EXTRA_KNOWN, studyRound.getKnownCount());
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