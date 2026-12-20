package com.example.cardflow;

import android.content.Intent;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.util.Log;
import android.view.View;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;
import android.widget.ProgressBar;
import android.widget.RadioButton;
import android.widget.RadioGroup;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.EdgeToEdge;
import androidx.activity.OnBackPressedCallback;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

import com.google.android.material.bottomnavigation.BottomNavigationView;
import com.google.android.material.button.MaterialButton;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class MainActivity extends AppCompatActivity {

    private static final String TAG = "MainActivity";
    private static final int PAGE_NONE = -1;
    private static final int PAGE_HOME = 0;
    private static final int PAGE_SETTINGS = 1;

    private final ExecutorService databaseExecutor = Executors.newSingleThreadExecutor();
    private final Handler mainHandler = new Handler(Looper.getMainLooper());

    private AppPreferences appPreferences;

    private View loadingContainer;
    private ProgressBar loadingProgress;
    private TextView loadingText;
    private TextView errorText;
    private View onboardingContainer;
    private View mainContainer;
    private View homeContainer;
    private View settingsContainer;
    private BottomNavigationView bottomNavigation;

    private RadioGroup onboardingBookGroup;
    private RadioButton onboardingCet4Button;
    private RadioButton onboardingCet6Button;
    private Spinner onboardingDailyGoalSpinner;
    private MaterialButton onboardingConfirmButton;

    private TextView currentWordbookText;
    private TextView homeProgressText;
    private MaterialButton startStudyButton;
    private MaterialButton weakWordsButton;
    private TextView homeStudyMessage;

    private RadioGroup settingsBookGroup;
    private RadioButton settingsCet4Button;
    private RadioButton settingsCet6Button;
    private Spinner settingsDailyGoalSpinner;
    private TextView settingsProgressText;

    private List<WordBook> wordBooks = Collections.emptyList();
    private int currentPage = PAGE_NONE;
    private boolean updatingSettingsBookGroup;
    private boolean updatingBottomNavigation;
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

        appPreferences = AppPreferences.from(this);
        bindViews();
        setupDailyGoalSpinners();
        setupInitialSelections();
        setupBottomNavigation();
        setupOnboardingButton();
        setupHomeButtons();
        setupSettingsListeners();
        setupBackNavigation();
        loadWordBooks();
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (!wordBooks.isEmpty() && appPreferences.isOnboardingCompleted()) {
            if (currentPage == PAGE_NONE) {
                showMainPage(PAGE_HOME);
            } else {
                refreshCurrentBookState();
            }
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
        loadingContainer = findViewById(R.id.loading_container);
        loadingProgress = findViewById(R.id.wordbook_loading_progress);
        loadingText = findViewById(R.id.wordbook_loading_text);
        errorText = findViewById(R.id.wordbook_error_text);
        onboardingContainer = findViewById(R.id.onboarding_container);
        mainContainer = findViewById(R.id.main_container);
        homeContainer = findViewById(R.id.home_container);
        settingsContainer = findViewById(R.id.settings_container);
        bottomNavigation = findViewById(R.id.bottom_navigation);

        onboardingBookGroup = findViewById(R.id.onboarding_book_group);
        onboardingCet4Button = findViewById(R.id.onboarding_cet4);
        onboardingCet6Button = findViewById(R.id.onboarding_cet6);
        onboardingDailyGoalSpinner = findViewById(R.id.onboarding_daily_goal_spinner);
        onboardingConfirmButton = findViewById(R.id.onboarding_confirm_button);

        currentWordbookText = findViewById(R.id.current_wordbook_text);
        homeProgressText = findViewById(R.id.home_progress_text);
        startStudyButton = findViewById(R.id.start_study_button);
        weakWordsButton = findViewById(R.id.weak_words_button);
        homeStudyMessage = findViewById(R.id.home_study_message);

        settingsBookGroup = findViewById(R.id.settings_book_group);
        settingsCet4Button = findViewById(R.id.settings_cet4);
        settingsCet6Button = findViewById(R.id.settings_cet6);
        settingsDailyGoalSpinner = findViewById(R.id.settings_daily_goal_spinner);
        settingsProgressText = findViewById(R.id.settings_progress_text);
    }

    private void setupDailyGoalSpinners() {
        populateDailyGoalSpinner(onboardingDailyGoalSpinner);
        populateDailyGoalSpinner(settingsDailyGoalSpinner);
        selectDailyGoal(onboardingDailyGoalSpinner, appPreferences.getDailyGoal());
        selectDailyGoal(settingsDailyGoalSpinner, appPreferences.getDailyGoal());
    }

    private void populateDailyGoalSpinner(Spinner spinner) {
        List<String> labels = new ArrayList<>();
        for (int goal : DailyGoalOptions.values()) {
            labels.add(getString(R.string.daily_goal_option_format, goal));
        }
        ArrayAdapter<String> adapter = new ArrayAdapter<>(
                this, android.R.layout.simple_spinner_item, labels);
        adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        spinner.setAdapter(adapter);
    }

    private void setupInitialSelections() {
        String selectedBookCode = appPreferences.getSelectedBookCode();
        onboardingBookGroup.check(bookCodeToRadioId(selectedBookCode, false));
        updatingSettingsBookGroup = true;
        settingsBookGroup.check(bookCodeToRadioId(selectedBookCode, true));
        updatingSettingsBookGroup = false;
    }

    private void setupBottomNavigation() {
        bottomNavigation.setOnItemSelectedListener(item -> {
            if (updatingBottomNavigation) {
                return true;
            }
            int targetPage = item.getItemId() == R.id.nav_settings
                    ? PAGE_SETTINGS
                    : PAGE_HOME;
            if (targetPage != currentPage) {
                showMainPage(targetPage);
            }
            return true;
        });
    }

    private void setupOnboardingButton() {
        onboardingConfirmButton.setOnClickListener(view -> confirmOnboarding());
    }

    private void setupHomeButtons() {
        startStudyButton.setOnClickListener(view -> startStudyRound());
        weakWordsButton.setOnClickListener(view -> openWeakWords());
    }

    private void setupSettingsListeners() {
        settingsBookGroup.setOnCheckedChangeListener((group, checkedId) -> {
            if (updatingSettingsBookGroup) {
                return;
            }
            WordBook selected = findBookByCheckedId(checkedId);
            if (selected == null) {
                return;
            }
            if (!selected.getCode().equals(appPreferences.getSelectedBookCode())) {
                appPreferences.setSelectedBookCode(selected.getCode());
            }
            onboardingBookGroup.check(bookCodeToRadioId(selected.getCode(), false));
            showSelectedBook(selected);
            refreshCurrentBookState();
        });

        settingsDailyGoalSpinner.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            @Override
            public void onItemSelected(AdapterView<?> parent, View view, int position, long id) {
                int selectedGoal = DailyGoalOptions.values().get(position);
                if (selectedGoal != appPreferences.getDailyGoal()) {
                    appPreferences.setDailyGoal(selectedGoal);
                }
            }

            @Override
            public void onNothingSelected(AdapterView<?> parent) {
                // The spinner always has a selected value.
            }
        });
    }

    private void setupBackNavigation() {
        getOnBackPressedDispatcher().addCallback(this, new OnBackPressedCallback(true) {
            @Override
            public void handleOnBackPressed() {
                if (currentPage == PAGE_SETTINGS) {
                    showMainPage(PAGE_HOME);
                    return;
                }
                setEnabled(false);
                getOnBackPressedDispatcher().onBackPressed();
            }
        });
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
        WordBook cet4 = findBookByCode(DailyGoalOptions.BOOK_CET4);
        WordBook cet6 = findBookByCode(DailyGoalOptions.BOOK_CET6);
        updateBookOptionLabels(onboardingCet4Button, cet4);
        updateBookOptionLabels(onboardingCet6Button, cet6);
        updateBookOptionLabels(settingsCet4Button, cet4);
        updateBookOptionLabels(settingsCet6Button, cet6);

        String selectedCode = appPreferences.getSelectedBookCode();
        onboardingBookGroup.check(bookCodeToRadioId(selectedCode, false));
        updatingSettingsBookGroup = true;
        settingsBookGroup.check(bookCodeToRadioId(selectedCode, true));
        updatingSettingsBookGroup = false;
        selectDailyGoal(onboardingDailyGoalSpinner, appPreferences.getDailyGoal());
        selectDailyGoal(settingsDailyGoalSpinner, appPreferences.getDailyGoal());

        WordBook selectedBook = findBookByCode(selectedCode);
        if (selectedBook != null) {
            showSelectedBook(selectedBook);
        }

        loadingContainer.setVisibility(View.GONE);
        errorText.setVisibility(View.GONE);
        if (appPreferences.isOnboardingCompleted()) {
            showMainPage(PAGE_HOME);
        } else {
            showOnboarding();
        }
    }

    private void updateBookOptionLabels(RadioButton button, WordBook book) {
        button.setText(getString(
                R.string.wordbook_option_format, book.getName(), book.getWordCount()));
    }

    private void showOnboarding() {
        onboardingContainer.setVisibility(View.VISIBLE);
        mainContainer.setVisibility(View.GONE);
        homeContainer.setVisibility(View.GONE);
        settingsContainer.setVisibility(View.GONE);
        currentPage = PAGE_NONE;

        String selectedCode = appPreferences.getSelectedBookCode();
        onboardingBookGroup.check(bookCodeToRadioId(selectedCode, false));
        selectDailyGoal(onboardingDailyGoalSpinner, appPreferences.getDailyGoal());
    }

    private void confirmOnboarding() {
        WordBook selectedBook = findBookByCheckedId(onboardingBookGroup.getCheckedRadioButtonId());
        if (selectedBook == null) {
            selectedBook = findBookByCode(DailyGoalOptions.BOOK_CET4);
        }
        if (selectedBook == null) {
            return;
        }
        int dailyGoal = selectedGoal(onboardingDailyGoalSpinner);
        appPreferences.completeOnboarding(selectedBook.getCode(), dailyGoal);
        syncSettingsFromPreferences();
        showSelectedBook(selectedBook);
        showMainPage(PAGE_HOME);
    }

    private void showMainPage(int page) {
        currentPage = page;
        loadingContainer.setVisibility(View.GONE);
        errorText.setVisibility(View.GONE);
        onboardingContainer.setVisibility(View.GONE);
        mainContainer.setVisibility(View.VISIBLE);
        homeContainer.setVisibility(page == PAGE_HOME ? View.VISIBLE : View.GONE);
        settingsContainer.setVisibility(page == PAGE_SETTINGS ? View.VISIBLE : View.GONE);

        int selectedItemId = page == PAGE_SETTINGS ? R.id.nav_settings : R.id.nav_home;
        if (bottomNavigation.getSelectedItemId() != selectedItemId) {
            updatingBottomNavigation = true;
            bottomNavigation.setSelectedItemId(selectedItemId);
            updatingBottomNavigation = false;
        }

        WordBook selectedBook = findBookByCode(appPreferences.getSelectedBookCode());
        if (selectedBook != null) {
            showSelectedBook(selectedBook);
        }
        if (page == PAGE_SETTINGS) {
            syncSettingsFromPreferences();
        }
        refreshCurrentBookState();
    }

    private void syncSettingsFromPreferences() {
        String selectedCode = appPreferences.getSelectedBookCode();
        updatingSettingsBookGroup = true;
        settingsBookGroup.check(bookCodeToRadioId(selectedCode, true));
        updatingSettingsBookGroup = false;
        selectDailyGoal(settingsDailyGoalSpinner, appPreferences.getDailyGoal());
    }

    private void refreshCurrentBookState() {
        WordBook selected = findBookByCode(appPreferences.getSelectedBookCode());
        if (selected == null) {
            return;
        }

        final int requestId = ++progressRequestId;
        final String bookCode = selected.getCode();
        final long bookId = selected.getId();
        startStudyButton.setEnabled(false);
        homeStudyMessage.setVisibility(View.GONE);
        homeProgressText.setText(R.string.home_progress_loading);
        settingsProgressText.setText(R.string.home_progress_loading);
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
                    settingsProgressText.setText(R.string.progress_load_failed);
                    startStudyButton.setEnabled(false);
                    homeStudyMessage.setVisibility(View.GONE);
                });
            }
        });
    }

    private boolean isCurrentProgressRequest(int requestId, String bookCode) {
        return requestId == progressRequestId
                && bookCode.equals(appPreferences.getSelectedBookCode())
                && !isFinishing()
                && !isDestroyed();
    }

    private void applyBookProgress(BookProgress progress) {
        String progressText = getString(
                R.string.book_progress_format,
                progress.getKnownCount(),
                progress.getWeakCount(),
                progress.getUnseenCount());
        homeProgressText.setText(progressText);
        settingsProgressText.setText(progressText);
        weakWordsButton.setText(getString(R.string.weak_words_entry_format, progress.getWeakCount()));
        weakWordsButton.setEnabled(true);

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
        WordBook selectedBook = findBookByCode(appPreferences.getSelectedBookCode());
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
        WordBook selectedBook = findBookByCode(appPreferences.getSelectedBookCode());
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
                    if (!bookCode.equals(appPreferences.getSelectedBookCode())) {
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
                    if (bookCode.equals(appPreferences.getSelectedBookCode())) {
                        refreshCurrentBookState();
                    }
                });
            }
        });
    }

    private boolean hasBothBooks(List<WordBook> books) {
        return findBookByCode(books, DailyGoalOptions.BOOK_CET4) != null
                && findBookByCode(books, DailyGoalOptions.BOOK_CET6) != null;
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
        if (checkedId == R.id.onboarding_cet4 || checkedId == R.id.settings_cet4) {
            return findBookByCode(DailyGoalOptions.BOOK_CET4);
        }
        if (checkedId == R.id.onboarding_cet6 || checkedId == R.id.settings_cet6) {
            return findBookByCode(DailyGoalOptions.BOOK_CET6);
        }
        return null;
    }

    private int bookCodeToRadioId(String bookCode, boolean settings) {
        if (DailyGoalOptions.BOOK_CET6.equals(bookCode)) {
            return settings ? R.id.settings_cet6 : R.id.onboarding_cet6;
        }
        return settings ? R.id.settings_cet4 : R.id.onboarding_cet4;
    }

    private void selectDailyGoal(Spinner spinner, int dailyGoal) {
        int index = DailyGoalOptions.values().indexOf(dailyGoal);
        if (index >= 0) {
            spinner.setSelection(index);
        }
    }

    private int selectedGoal(Spinner spinner) {
        int position = spinner.getSelectedItemPosition();
        if (position < 0 || position >= DailyGoalOptions.values().size()) {
            return DailyGoalOptions.DEFAULT;
        }
        return DailyGoalOptions.values().get(position);
    }

    private void showSelectedBook(WordBook book) {
        currentWordbookText.setText(getString(R.string.current_wordbook_format, book.getName()));
    }

    private void showPreparing() {
        loadingContainer.setVisibility(View.VISIBLE);
        loadingProgress.setVisibility(View.VISIBLE);
        loadingText.setVisibility(View.VISIBLE);
        errorText.setVisibility(View.GONE);
        onboardingContainer.setVisibility(View.GONE);
        mainContainer.setVisibility(View.GONE);
        currentPage = PAGE_NONE;
        startStudyButton.setEnabled(false);
        weakWordsButton.setEnabled(false);
    }

    private void showError() {
        loadingContainer.setVisibility(View.GONE);
        errorText.setVisibility(View.VISIBLE);
        onboardingContainer.setVisibility(View.GONE);
        mainContainer.setVisibility(View.GONE);
        currentPage = PAGE_NONE;
        startStudyButton.setEnabled(false);
        weakWordsButton.setEnabled(false);
    }
}