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
    private TextView homeProgressText;
    private RadioGroup wordbookGroup;
    private RadioButton cet4Button;
    private RadioButton cet6Button;
    private TextView errorText;
    private MaterialButton startStudyButton;
    private MaterialButton weakWordsButton;
    private TextView homeStudyMessage;

    private List<WordBook> wordBooks = Collections.emptyList();
    private boolean updatingSelection;
    private boolean studyLaunchInProgress;
    private int loadRequestId;
    private int studyRequestId;
    private int progressRequestId;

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
        setupWeakWordsButton();
        loadWordBooks();
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (!wordBooks.isEmpty()) {
            refreshCurrentBookState();
        }
    }

    @Override
    protected void onDestroy() {
        loadRequestId++;
        studyRequestId++;
        progressRequestId++;
        databaseExecutor.shutdownNow();
        mainHandler.removeCallbacksAndMessages(null);
        super.onDestroy();
    }

    private void bindViews() {
        loadingProgress = findViewById(R.id.wordbook_loading_progress);
        loadingText = findViewById(R.id.wordbook_loading_text);
        wordbookContent = findViewById(R.id.wordbook_content);
        currentWordbookText = findViewById(R.id.current_wordbook_text);
        homeProgressText = findViewById(R.id.home_progress_text);
        wordbookGroup = findViewById(R.id.wordbook_group);
        cet4Button = findViewById(R.id.wordbook_cet4);
        cet6Button = findViewById(R.id.wordbook_cet6);
        errorText = findViewById(R.id.wordbook_error_text);
        startStudyButton = findViewById(R.id.start_study_button);
        weakWordsButton = findViewById(R.id.weak_words_button);
        homeStudyMessage = findViewById(R.id.home_study_message);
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
                refreshCurrentBookState();
            }
        });
    }

    private void setupStartButton() {
        startStudyButton.setOnClickListener(view -> startStudyRound());
    }

    private void setupWeakWordsButton() {
        weakWordsButton.setOnClickListener(view -> openWeakWords());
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
        refreshCurrentBookState();
    }

    private void refreshCurrentBookState() {
        WordBook selected = findBookByCode(getSavedBookCode());
        if (selected == null) {
            return;
        }

        final int requestId = ++progressRequestId;
        final String bookCode = selected.getCode();
        final long bookId = selected.getId();
        startStudyButton.setEnabled(false);
        homeStudyMessage.setVisibility(View.GONE);
        homeProgressText.setText(R.string.home_progress_loading);
        weakWordsButton.setText(R.string.weak_words_entry_loading);
        weakWordsButton.setEnabled(false);

        databaseExecutor.execute(() -> {
            try {
                BookProgress progress;
                CardFlowDatabaseHelper helper = new CardFlowDatabaseHelper(getApplicationContext());
                try {
                    progress = helper.getBookProgress(bookId);
                } finally {
                    helper.close();
                }
                mainHandler.post(() -> {
                    if (!isCurrentProgressRequest(requestId, bookCode)) {
                        return;
                    }
                    applyBookProgress(progress);
                });
            } catch (Exception error) {
                Log.e(TAG, "Unable to read book progress", error);
                mainHandler.post(() -> {
                    if (!isCurrentProgressRequest(requestId, bookCode)) {
                        return;
                    }
                    homeProgressText.setText(R.string.progress_load_failed);
                    startStudyButton.setEnabled(false);
                    homeStudyMessage.setVisibility(View.GONE);
                });
            }
        });
    }

    private boolean isCurrentProgressRequest(int requestId, String bookCode) {
        return requestId == progressRequestId
                && bookCode.equals(getSavedBookCode())
                && !isFinishing()
                && !isDestroyed();
    }

    private void applyBookProgress(BookProgress progress) {
        weakWordsButton.setText(getString(R.string.weak_words_entry_format, progress.getWeakCount()));
        weakWordsButton.setEnabled(true);
        homeProgressText.setText(getString(
                R.string.book_progress_format,
                progress.getKnownCount(),
                progress.getWeakCount(),
                progress.getUnseenCount()));

        if (progress.hasActiveSession()) {
            startStudyButton.setText(getString(
                    R.string.continue_study_format,
                    progress.getActiveCurrentNumber(),
                    progress.getActiveTotalCount()));
            startStudyButton.setEnabled(true);
            homeStudyMessage.setVisibility(View.GONE);
        } else if (progress.getWeakCount() > 0 || progress.getUnseenCount() > 0) {
            startStudyButton.setText(R.string.start_study);
            startStudyButton.setEnabled(true);
            homeStudyMessage.setVisibility(View.GONE);
        } else {
            startStudyButton.setText(R.string.start_study);
            startStudyButton.setEnabled(false);
            homeStudyMessage.setText(R.string.study_no_words);
            homeStudyMessage.setVisibility(View.VISIBLE);
        }
    }

    private void openWeakWords() {
        WordBook selectedBook = findBookByCode(getSavedBookCode());
        if (selectedBook == null) {
            return;
        }
        Intent intent = new Intent(this, WeakWordsActivity.class);
        intent.putExtra(WeakWordsActivity.EXTRA_BOOK_ID, selectedBook.getId());
        intent.putExtra(WeakWordsActivity.EXTRA_BOOK_NAME, selectedBook.getName());
        startActivity(intent);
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
        final String bookCode = selectedBook.getCode();
        databaseExecutor.execute(() -> {
            try {
                StudySession session;
                CardFlowDatabaseHelper helper = new CardFlowDatabaseHelper(getApplicationContext());
                try {
                    session = helper.getOrCreateActiveSession(selectedBook.getId());
                } finally {
                    helper.close();
                }

                mainHandler.post(() -> {
                    if (requestId != studyRequestId || isFinishing() || isDestroyed()) {
                        return;
                    }
                    studyLaunchInProgress = false;
                    if (!bookCode.equals(getSavedBookCode())) {
                        return;
                    }
                    if (session == null) {
                        Toast.makeText(this, R.string.study_no_words, Toast.LENGTH_SHORT).show();
                        refreshCurrentBookState();
                        return;
                    }

                    Intent intent = new Intent(MainActivity.this, StudyActivity.class);
                    intent.putExtra(StudyActivity.EXTRA_BOOK_ID, selectedBook.getId());
                    intent.putExtra(StudyActivity.EXTRA_SESSION_ID, session.getId());
                    startActivity(intent);
                });
            } catch (Exception error) {
                Log.e(TAG, "Unable to start study session", error);
                mainHandler.post(() -> {
                    if (requestId != studyRequestId || isFinishing() || isDestroyed()) {
                        return;
                    }
                    studyLaunchInProgress = false;
                    Toast.makeText(this, R.string.study_load_failed, Toast.LENGTH_SHORT).show();
                    if (bookCode.equals(getSavedBookCode())) {
                        refreshCurrentBookState();
                    }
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
        homeProgressText.setText(R.string.home_progress_loading);
        homeStudyMessage.setVisibility(View.GONE);
        startStudyButton.setEnabled(false);
        weakWordsButton.setText(R.string.weak_words_entry_loading);
        weakWordsButton.setEnabled(false);
    }

    private void showError() {
        loadingProgress.setVisibility(View.GONE);
        loadingText.setVisibility(View.GONE);
        wordbookContent.setVisibility(View.GONE);
        startStudyButton.setEnabled(false);
        weakWordsButton.setEnabled(false);
        errorText.setText(R.string.wordbook_prepare_failed);
        errorText.setVisibility(View.VISIBLE);
    }
}