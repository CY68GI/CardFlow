package com.example.cardflow;

import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.util.Log;
import android.view.View;
import android.widget.ProgressBar;
import android.widget.RadioButton;
import android.widget.RadioGroup;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

import com.google.android.material.button.MaterialButton;

import java.util.Collections;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class MainActivity extends AppCompatActivity {

    private static final String TAG = "MainActivity";
    private static final String PREFS_NAME = "cardflow_prefs";
    private static final String KEY_SELECTED_BOOK_CODE = "selected_book_code";
    private static final String DEFAULT_BOOK_CODE = "cet4";

    private final ExecutorService databaseExecutor = Executors.newSingleThreadExecutor();
    private final Handler mainHandler = new Handler(Looper.getMainLooper());

    private ProgressBar loadingProgress;
    private TextView loadingText;
    private View wordbookContent;
    private TextView currentWordbookText;
    private RadioGroup wordbookGroup;
    private RadioButton cet4Button;
    private RadioButton cet6Button;
    private TextView errorText;
    private MaterialButton startStudyButton;

    private List<WordBook> wordBooks = Collections.emptyList();
    private boolean updatingSelection;
    private boolean studyLaunchInProgress;
    private int loadRequestId;
    private int studyRequestId;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_main);

        View root = findViewById(R.id.main);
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

        bindViews();
        setupBookSelection();
        setupStartButton();
        loadWordBooks();
    }

    @Override
    protected void onDestroy() {
        loadRequestId++;
        studyRequestId++;
        databaseExecutor.shutdownNow();
        mainHandler.removeCallbacksAndMessages(null);
        super.onDestroy();
    }

    private void bindViews() {
        loadingProgress = findViewById(R.id.wordbook_loading_progress);
        loadingText = findViewById(R.id.wordbook_loading_text);
        wordbookContent = findViewById(R.id.wordbook_content);
        currentWordbookText = findViewById(R.id.current_wordbook_text);
        wordbookGroup = findViewById(R.id.wordbook_group);
        cet4Button = findViewById(R.id.wordbook_cet4);
        cet6Button = findViewById(R.id.wordbook_cet6);
        errorText = findViewById(R.id.wordbook_error_text);
        startStudyButton = findViewById(R.id.start_study_button);
    }

    private void setupBookSelection() {
        wordbookGroup.setOnCheckedChangeListener((group, checkedId) -> {
            if (updatingSelection) {
                return;
            }
            WordBook selected = findBookByCheckedId(checkedId);
            if (selected != null) {
                showSelectedBook(selected);
                saveSelectedBookCode(selected.getCode());
            }
        });
    }

    private void setupStartButton() {
        startStudyButton.setOnClickListener(view -> startStudyRound());
    }

    private void loadWordBooks() {
        showPreparing();
        final int requestId = ++loadRequestId;
        databaseExecutor.execute(() -> {
            try {
                List<WordBook> loadedBooks;
                CardFlowDatabaseHelper helper = new CardFlowDatabaseHelper(getApplicationContext());
                try {
                    loadedBooks = helper.getWordBooks();
                } finally {
                    helper.close();
                }
                mainHandler.post(() -> {
                    if (requestId != loadRequestId || isFinishing() || isDestroyed()) {
                        return;
                    }
                    onWordBooksLoaded(loadedBooks);
                });
            } catch (Exception error) {
                Log.e(TAG, "Unable to prepare wordbooks", error);
                mainHandler.post(() -> {
                    if (requestId != loadRequestId || isFinishing() || isDestroyed()) {
                        return;
                    }
                    showError();
                });
            }
        });
    }

    private void onWordBooksLoaded(List<WordBook> loadedBooks) {
        if (!hasBothBooks(loadedBooks)) {
            Log.e(TAG, "Built-in wordbooks are incomplete");
            showError();
            return;
        }

        wordBooks = loadedBooks;
        WordBook cet4 = findBookByCode("cet4");
        WordBook cet6 = findBookByCode("cet6");
        cet4Button.setText(getString(R.string.wordbook_option_format,
                cet4.getName(), cet4.getWordCount()));
        cet6Button.setText(getString(R.string.wordbook_option_format,
                cet6.getName(), cet6.getWordCount()));

        WordBook selected = findBookByCode(getSavedBookCode());
        if (selected == null) {
            selected = cet4;
            saveSelectedBookCode(selected.getCode());
        }

        updatingSelection = true;
        wordbookGroup.check("cet6".equals(selected.getCode())
                ? R.id.wordbook_cet6
                : R.id.wordbook_cet4);
        showSelectedBook(selected);
        updatingSelection = false;
        showReady();
    }

    private void startStudyRound() {
        if (studyLaunchInProgress) {
            return;
        }
        WordBook selectedBook = findBookByCode(getSavedBookCode());
        if (selectedBook == null) {
            return;
        }

        studyLaunchInProgress = true;
        startStudyButton.setEnabled(false);
        final int requestId = ++studyRequestId;
        databaseExecutor.execute(() -> {
            try {
                List<Word> candidates;
                CardFlowDatabaseHelper helper = new CardFlowDatabaseHelper(getApplicationContext());
                try {
                    candidates = helper.getWordsForBook(selectedBook.getId());
                } finally {
                    helper.close();
                }
                List<Word> selectedWords = StudyQueuePolicy.selectWords(candidates);

                mainHandler.post(() -> {
                    if (requestId != studyRequestId || isFinishing() || isDestroyed()) {
                        return;
                    }
                    studyLaunchInProgress = false;
                    startStudyButton.setEnabled(true);
                    if (selectedWords.isEmpty()) {
                        Toast.makeText(this, R.string.study_no_words, Toast.LENGTH_SHORT).show();
                        return;
                    }

                    long[] wordIds = new long[selectedWords.size()];
                    for (int index = 0; index < selectedWords.size(); index++) {
                        wordIds[index] = selectedWords.get(index).getId();
                    }
                    Intent intent = new Intent(MainActivity.this, StudyActivity.class);
                    intent.putExtra(StudyActivity.EXTRA_BOOK_ID, selectedBook.getId());
                    intent.putExtra(StudyActivity.EXTRA_WORD_IDS, wordIds);
                    startActivity(intent);
                });
            } catch (Exception error) {
                Log.e(TAG, "Unable to build study queue", error);
                mainHandler.post(() -> {
                    if (requestId != studyRequestId || isFinishing() || isDestroyed()) {
                        return;
                    }
                    studyLaunchInProgress = false;
                    startStudyButton.setEnabled(true);
                    Toast.makeText(this, R.string.study_load_failed, Toast.LENGTH_SHORT).show();
                });
            }
        });
    }

    private boolean hasBothBooks(List<WordBook> books) {
        return findBookByCode(books, "cet4") != null && findBookByCode(books, "cet6") != null;
    }

    private WordBook findBookByCode(String code) {
        return findBookByCode(wordBooks, code);
    }

    private static WordBook findBookByCode(List<WordBook> books, String code) {
        for (WordBook book : books) {
            if (book.getCode().equals(code)) {
                return book;
            }
        }
        return null;
    }

    private WordBook findBookByCheckedId(int checkedId) {
        if (checkedId == R.id.wordbook_cet4) {
            return findBookByCode("cet4");
        }
        if (checkedId == R.id.wordbook_cet6) {
            return findBookByCode("cet6");
        }
        return null;
    }

    private String getSavedBookCode() {
        SharedPreferences preferences = getSharedPreferences(PREFS_NAME, MODE_PRIVATE);
        String savedCode = preferences.getString(KEY_SELECTED_BOOK_CODE, DEFAULT_BOOK_CODE);
        if ("cet4".equals(savedCode) || "cet6".equals(savedCode)) {
            return savedCode;
        }
        return DEFAULT_BOOK_CODE;
    }

    private void saveSelectedBookCode(String code) {
        getSharedPreferences(PREFS_NAME, MODE_PRIVATE)
                .edit()
                .putString(KEY_SELECTED_BOOK_CODE, code)
                .apply();
    }

    private void showSelectedBook(WordBook book) {
        currentWordbookText.setText(getString(R.string.current_wordbook_format, book.getName()));
    }

    private void showPreparing() {
        loadingProgress.setVisibility(View.VISIBLE);
        loadingText.setVisibility(View.VISIBLE);
        wordbookContent.setVisibility(View.GONE);
        errorText.setVisibility(View.GONE);
        startStudyButton.setEnabled(false);
    }

    private void showReady() {
        loadingProgress.setVisibility(View.GONE);
        loadingText.setVisibility(View.GONE);
        errorText.setVisibility(View.GONE);
        wordbookContent.setVisibility(View.VISIBLE);
        startStudyButton.setEnabled(true);
    }

    private void showError() {
        loadingProgress.setVisibility(View.GONE);
        loadingText.setVisibility(View.GONE);
        wordbookContent.setVisibility(View.GONE);
        startStudyButton.setEnabled(false);
        errorText.setText(R.string.wordbook_prepare_failed);
        errorText.setVisibility(View.VISIBLE);
    }
}