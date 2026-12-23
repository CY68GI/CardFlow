package com.example.cardflow;

import android.content.Intent;
import android.graphics.Color;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.util.Log;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.view.inputmethod.EditorInfo;
import android.view.inputmethod.InputMethodManager;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.ListView;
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

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class MainActivity extends AppCompatActivity {

    private static final String TAG = "MainActivity";
    private static final int PAGE_NONE = -1;
    private static final int PAGE_HOME = 0;
    private static final int PAGE_SETTINGS = 1;
    private static final int PAGE_SEARCH = 2;
    private static final int PAGE_STATISTICS = 3;
    private static final int PAGE_PRACTICE = 4;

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
    private View searchContainer;
    private View statisticsContainer;
    private View practiceContainer;
    private BottomNavigationView bottomNavigation;

    private RadioGroup onboardingBookGroup;
    private RadioButton onboardingCet4Button;
    private RadioButton onboardingCet6Button;
    private Spinner onboardingDailyGoalSpinner;
    private MaterialButton onboardingConfirmButton;

    private TextView homeStreakText;
    private TextView currentWordbookText;
    private TextView homeProgressText;
    private TextView homeEstimatedDaysText;
    private TextView homeTodayStatusText;
    private TextView homeTodayCountText;
    private MaterialButton startStudyButton;
    private MaterialButton reviewButton;
    private TextView homeStudyMessage;

    private RadioGroup settingsBookGroup;
    private RadioButton settingsCet4Button;
    private RadioButton settingsCet6Button;
    private Spinner settingsDailyGoalSpinner;
    private TextView settingsProgressText;

    private TextView searchBookText;
    private EditText searchInput;
    private MaterialButton searchSubmitButton;
    private TextView searchStatusText;
    private ListView searchResultsList;
    private WordSearchResultAdapter searchAdapter;

    private TextView statisticsBookText;
    private TextView statisticsStatusText;
    private MaterialButton statisticsRetryButton;
    private View statisticsContent;
    private TextView statisticsMasteryText;
    private TextView statisticsPercentText;
    private TextView statisticsWrongText;
    private TextView statisticsCompletedDaysText;
    private TextView statisticsTodayCountText;
    private TextView statisticsTodayStatusText;
    private TextView statisticsStreakText;
    private LinearLayout statisticsChartContainer;

    private TextView practiceBookText;
    private TextView practiceWrongCountText;
    private MaterialButton practiceWrongStartButton;
    private TextView practiceSpellingCountText;
    private MaterialButton practiceSpellingStartButton;
    private MaterialButton practiceRetryButton;

    private List<WordBook> wordBooks = Collections.emptyList();
    private int currentPage = PAGE_NONE;
    private boolean updatingSettingsBookGroup;
    private boolean updatingBottomNavigation;
    private boolean studyLaunchInProgress;
    private int loadRequestId;
    private int studyRequestId;
    private int progressRequestId;
    private int goalChangeRequestId;
    private int searchRequestId;
    private String searchedBookCode;
    private int statisticsRequestId;
    private int practiceRequestId;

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
        setupSearchListeners();
        setupStatisticsListeners();
        setupPracticeListeners();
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
                if (currentPage == PAGE_STATISTICS) {
                    refreshStatistics();
                }
                if (currentPage == PAGE_PRACTICE) {
                    refreshPracticeCandidates();
                }
            }
        }
    }

    @Override
    protected void onDestroy() {
        loadRequestId++;
        studyRequestId++;
        progressRequestId++;
        goalChangeRequestId++;
        searchRequestId++;
        statisticsRequestId++;
        practiceRequestId++;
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
        searchContainer = findViewById(R.id.search_container);
        statisticsContainer = findViewById(R.id.statistics_container);
        practiceContainer = findViewById(R.id.practice_container);
        bottomNavigation = findViewById(R.id.bottom_navigation);

        onboardingBookGroup = findViewById(R.id.onboarding_book_group);
        onboardingCet4Button = findViewById(R.id.onboarding_cet4);
        onboardingCet6Button = findViewById(R.id.onboarding_cet6);
        onboardingDailyGoalSpinner = findViewById(R.id.onboarding_daily_goal_spinner);
        onboardingConfirmButton = findViewById(R.id.onboarding_confirm_button);

        homeStreakText = findViewById(R.id.home_streak_text);
        currentWordbookText = findViewById(R.id.current_wordbook_text);
        homeProgressText = findViewById(R.id.home_progress_text);
        homeEstimatedDaysText = findViewById(R.id.home_estimated_days_text);
        homeTodayStatusText = findViewById(R.id.home_today_status_text);
        homeTodayCountText = findViewById(R.id.home_today_count_text);
        startStudyButton = findViewById(R.id.start_study_button);
        reviewButton = findViewById(R.id.home_review_button);
        homeStudyMessage = findViewById(R.id.home_study_message);

        settingsBookGroup = findViewById(R.id.settings_book_group);
        settingsCet4Button = findViewById(R.id.settings_cet4);
        settingsCet6Button = findViewById(R.id.settings_cet6);
        settingsDailyGoalSpinner = findViewById(R.id.settings_daily_goal_spinner);
        settingsProgressText = findViewById(R.id.settings_progress_text);

        searchBookText = findViewById(R.id.search_book_text);
        searchInput = findViewById(R.id.search_input);
        searchSubmitButton = findViewById(R.id.search_submit_button);
        searchStatusText = findViewById(R.id.search_status_text);
        searchResultsList = findViewById(R.id.search_results_list);
        searchAdapter = new WordSearchResultAdapter(this);
        searchResultsList.setAdapter(searchAdapter);

        statisticsBookText = findViewById(R.id.statistics_book_text);
        statisticsStatusText = findViewById(R.id.statistics_status_text);
        statisticsRetryButton = findViewById(R.id.statistics_retry_button);
        statisticsContent = findViewById(R.id.statistics_content);
        statisticsMasteryText = findViewById(R.id.statistics_mastery_text);
        statisticsPercentText = findViewById(R.id.statistics_percent_text);
        statisticsWrongText = findViewById(R.id.statistics_wrong_text);
        statisticsCompletedDaysText = findViewById(R.id.statistics_completed_days_text);
        statisticsTodayCountText = findViewById(R.id.statistics_today_count_text);
        statisticsTodayStatusText = findViewById(R.id.statistics_today_status_text);
        statisticsStreakText = findViewById(R.id.statistics_streak_text);
        statisticsChartContainer = findViewById(R.id.statistics_chart_container);

        practiceBookText = findViewById(R.id.practice_book_text);
        practiceWrongCountText = findViewById(R.id.practice_wrong_count_text);
        practiceWrongStartButton = findViewById(R.id.practice_wrong_start_button);
        practiceSpellingCountText = findViewById(R.id.practice_spelling_count_text);
        practiceSpellingStartButton = findViewById(R.id.practice_spelling_start_button);
        practiceRetryButton = findViewById(R.id.practice_retry_button);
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
            int targetPage = pageForMenuItem(item.getItemId());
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
        reviewButton.setOnClickListener(view -> openReview());
    }

    private void setupSearchListeners() {
        searchSubmitButton.setOnClickListener(view -> submitSearch());
        searchInput.setOnEditorActionListener((view, actionId, event) -> {
            if (actionId == EditorInfo.IME_ACTION_SEARCH) {
                submitSearch();
                return true;
            }
            return false;
        });
    }

    private void setupStatisticsListeners() {
        statisticsRetryButton.setOnClickListener(view -> refreshStatistics());
    }

    private void setupPracticeListeners() {
        practiceWrongStartButton.setOnClickListener(view -> openWrongReview());
        practiceSpellingStartButton.setOnClickListener(view -> openSpellingPractice());
        practiceRetryButton.setOnClickListener(view -> refreshPracticeCandidates());
    }

    private int pageForMenuItem(int itemId) {
        if (itemId == R.id.nav_settings) {
            return PAGE_SETTINGS;
        }
        if (itemId == R.id.nav_search) {
            return PAGE_SEARCH;
        }
        if (itemId == R.id.nav_statistics) {
            return PAGE_STATISTICS;
        }
        if (itemId == R.id.nav_practice) {
            return PAGE_PRACTICE;
        }
        return PAGE_HOME;
    }

    private int menuItemForPage(int page) {
        if (page == PAGE_SETTINGS) {
            return R.id.nav_settings;
        }
        if (page == PAGE_SEARCH) {
            return R.id.nav_search;
        }
        if (page == PAGE_STATISTICS) {
            return R.id.nav_statistics;
        }
        if (page == PAGE_PRACTICE) {
            return R.id.nav_practice;
        }
        return R.id.nav_home;
    }

    private void submitSearch() {
        WordBook selected = findBookByCode(appPreferences.getSelectedBookCode());
        if (selected == null) {
            return;
        }
        WordSearchQuery query = WordSearchQuery.from(searchInput.getText().toString());
        final int requestId = ++searchRequestId;
        hideKeyboard();
        searchAdapter.setItems(Collections.emptyList());
        searchResultsList.setVisibility(View.GONE);
        if (query.isBlank()) {
            searchedBookCode = null;
            searchStatusText.setText(R.string.search_empty_query);
            searchStatusText.setVisibility(View.VISIBLE);
            return;
        }

        final String bookCode = selected.getCode();
        final long bookId = selected.getId();
        searchedBookCode = null;
        searchStatusText.setText(R.string.search_loading);
        searchStatusText.setVisibility(View.VISIBLE);
        databaseExecutor.execute(() -> {
            try {
                List<WordSearchItem> results;
                try (WordSearchRepository repository =
                             new WordSearchRepository(getApplicationContext())) {
                    results = repository.search(bookId, query);
                }
                mainHandler.post(() -> {
                    if (!isCurrentSearchRequest(requestId, bookCode)) {
                        return;
                    }
                    showSearchResults(bookCode, results);
                });
            } catch (Exception error) {
                Log.e(TAG, "Unable to search words", error);
                mainHandler.post(() -> {
                    if (isCurrentSearchRequest(requestId, bookCode)) {
                        showSearchFailure();
                    }
                });
            }
        });
    }

    private void showSearchResults(String bookCode, List<WordSearchItem> results) {
        searchedBookCode = bookCode;
        searchAdapter.setItems(results);
        if (results.isEmpty()) {
            searchStatusText.setText(R.string.search_no_results);
            searchStatusText.setVisibility(View.VISIBLE);
            searchResultsList.setVisibility(View.GONE);
            return;
        }
        searchStatusText.setVisibility(View.GONE);
        searchResultsList.setVisibility(View.VISIBLE);
        searchResultsList.setSelection(0);
    }

    private void showSearchFailure() {
        searchedBookCode = null;
        searchAdapter.setItems(Collections.emptyList());
        searchStatusText.setText(R.string.search_failed);
        searchStatusText.setVisibility(View.VISIBLE);
        searchResultsList.setVisibility(View.GONE);
    }

    private boolean isCurrentSearchRequest(int requestId, String bookCode) {
        return requestId == searchRequestId
                && bookCode.equals(appPreferences.getSelectedBookCode())
                && !isFinishing()
                && !isDestroyed();
    }

    private void resetSearchForBookChange() {
        searchRequestId++;
        searchedBookCode = null;
        if (searchAdapter != null) {
            searchAdapter.setItems(Collections.emptyList());
        }
        if (searchResultsList != null) {
            searchResultsList.setVisibility(View.GONE);
        }
        if (searchStatusText != null) {
            searchStatusText.setText(R.string.search_initial_hint);
            searchStatusText.setVisibility(View.VISIBLE);
        }
    }

    private void syncSearchPageForSelectedBook(WordBook selectedBook) {
        if (selectedBook == null) {
            return;
        }
        searchBookText.setText(getString(R.string.search_book_format, selectedBook.getName()));
        if (searchedBookCode != null && !searchedBookCode.equals(selectedBook.getCode())) {
            resetSearchForBookChange();
        }
    }

    private void hideKeyboard() {
        View focused = getCurrentFocus();
        if (focused == null) {
            return;
        }
        InputMethodManager manager = (InputMethodManager) getSystemService(INPUT_METHOD_SERVICE);
        if (manager != null) {
            manager.hideSoftInputFromWindow(focused.getWindowToken(), 0);
        }
    }

    private void refreshStatistics() {
        WordBook selected = findBookByCode(appPreferences.getSelectedBookCode());
        if (selected == null) {
            return;
        }
        final int requestId = ++statisticsRequestId;
        final String bookCode = selected.getCode();
        final long bookId = selected.getId();
        final int dailyGoal = appPreferences.getDailyGoal();
        final LocalDate today = LocalDate.now();
        statisticsBookText.setText(getString(R.string.statistics_book_format, selected.getName()));
        showStatisticsLoading();
        databaseExecutor.execute(() -> {
            try {
                LearningStatisticsSnapshot snapshot;
                try (LearningStatisticsRepository repository =
                             new LearningStatisticsRepository(getApplicationContext())) {
                    snapshot = repository.getStatistics(bookId, today, dailyGoal);
                }
                mainHandler.post(() -> {
                    if (!isCurrentStatisticsRequest(requestId, bookCode, dailyGoal)) {
                        return;
                    }
                    if (!today.equals(LocalDate.now())) {
                        refreshStatistics();
                        return;
                    }
                    applyStatistics(snapshot);
                });
            } catch (Exception error) {
                Log.e(TAG, "Unable to read learning statistics", error);
                mainHandler.post(() -> {
                    if (isCurrentStatisticsRequest(requestId, bookCode, dailyGoal)) {
                        showStatisticsFailure();
                    }
                });
            }
        });
    }

    private boolean isCurrentStatisticsRequest(int requestId, String bookCode, int dailyGoal) {
        return requestId == statisticsRequestId
                && currentPage == PAGE_STATISTICS
                && bookCode.equals(appPreferences.getSelectedBookCode())
                && dailyGoal == appPreferences.getDailyGoal()
                && !isFinishing()
                && !isDestroyed();
    }

    private void showStatisticsLoading() {
        statisticsStatusText.setText(R.string.statistics_loading);
        statisticsStatusText.setVisibility(View.VISIBLE);
        statisticsRetryButton.setVisibility(View.GONE);
        statisticsContent.setVisibility(View.GONE);
    }

    private void showStatisticsFailure() {
        statisticsStatusText.setText(R.string.statistics_load_failed);
        statisticsStatusText.setVisibility(View.VISIBLE);
        statisticsRetryButton.setVisibility(View.VISIBLE);
        statisticsContent.setVisibility(View.GONE);
    }

    private void applyStatistics(LearningStatisticsSnapshot snapshot) {
        BookLearningSummary summary = snapshot.getSummary();
        TodayBookState today = snapshot.getTodayState();
        statisticsMasteryText.setText(getString(
                R.string.statistics_mastery_format,
                summary.getMasteredCount(), summary.getTotalCount()));
        statisticsPercentText.setText(getString(
                R.string.statistics_percent_format,
                StatisticsCalculator.completionPercent(
                        summary.getMasteredCount(), summary.getTotalCount())));
        statisticsWrongText.setText(getString(
                R.string.statistics_wrong_format, snapshot.getTotalWrongCount()));
        statisticsCompletedDaysText.setText(getString(
                R.string.statistics_completed_days_format, snapshot.getCompletedDays()));
        statisticsTodayCountText.setText(getString(
                R.string.statistics_today_count_format, today.getLearnedCount()));
        statisticsTodayStatusText.setText(today.isCompleted()
                ? R.string.home_today_done : R.string.home_today_not_done);
        statisticsStreakText.setText(getString(
                R.string.home_streak_format, snapshot.getStreakDays()));
        renderStatisticsChart(snapshot.getRecentDays());
        statisticsStatusText.setVisibility(View.GONE);
        statisticsRetryButton.setVisibility(View.GONE);
        statisticsContent.setVisibility(View.VISIBLE);
    }

    private void renderStatisticsChart(List<DailyLearnedPoint> points) {
        statisticsChartContainer.removeAllViews();
        int maxBarHeight = dpToPx(120);
        int barWidth = dpToPx(22);
        int barAreaWidth = dpToPx(36);
        int squareRadius = dpToPx(4);
        int barColor = resolveThemeColor(android.R.attr.colorPrimary, Color.DKGRAY);
        int scaleMaximum = StatisticsCalculator.barScaleMaximum(points);
        DateTimeFormatter dateFormatter = DateTimeFormatter.ofPattern("M/d", Locale.getDefault());

        for (DailyLearnedPoint point : points) {
            LinearLayout column = new LinearLayout(this);
            column.setOrientation(LinearLayout.VERTICAL);
            column.setGravity(Gravity.CENTER_HORIZONTAL);

            TextView countText = new TextView(this);
            countText.setText(String.valueOf(point.getLearnedCount()));
            countText.setTextSize(TypedValue.COMPLEX_UNIT_SP, 14f);
            countText.setGravity(Gravity.CENTER);
            column.addView(countText, new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT));

            FrameLayout barArea = new FrameLayout(this);
            LinearLayout.LayoutParams areaParams = new LinearLayout.LayoutParams(
                    barAreaWidth, maxBarHeight);
            areaParams.topMargin = dpToPx(4);
            column.addView(barArea, areaParams);

            View bar = new View(this);
            GradientDrawable shape = new GradientDrawable();
            shape.setColor(barColor);
            shape.setCornerRadius(squareRadius);
            bar.setBackground(shape);
            int height = StatisticsCalculator.barHeight(
                    point.getLearnedCount(), scaleMaximum, maxBarHeight);
            FrameLayout.LayoutParams barParams = new FrameLayout.LayoutParams(
                    barWidth, height, Gravity.BOTTOM | Gravity.CENTER_HORIZONTAL);
            barArea.addView(bar, barParams);

            TextView dateText = new TextView(this);
            dateText.setText(point.getDate().format(dateFormatter));
            dateText.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12f);
            dateText.setGravity(Gravity.CENTER);
            LinearLayout.LayoutParams dateParams = new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT);
            dateParams.topMargin = dpToPx(4);
            column.addView(dateText, dateParams);

            LinearLayout.LayoutParams columnParams = new LinearLayout.LayoutParams(
                    0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f);
            statisticsChartContainer.addView(column, columnParams);
        }
    }

    private int dpToPx(int dp) {
        return Math.round(dp * getResources().getDisplayMetrics().density);
    }

    private int resolveThemeColor(int attribute, int fallback) {
        TypedValue value = new TypedValue();
        if (!getTheme().resolveAttribute(attribute, value, true)) {
            return fallback;
        }
        if (value.resourceId != 0) {
            return getColor(value.resourceId);
        }
        return value.data;
    }

    private void refreshPracticeCandidates() {
        WordBook selected = findBookByCode(appPreferences.getSelectedBookCode());
        if (selected == null) {
            return;
        }
        final int requestId = ++practiceRequestId;
        final String bookCode = selected.getCode();
        final long bookId = selected.getId();
        practiceBookText.setText(getString(R.string.practice_book_format, selected.getName()));
        practiceWrongCountText.setText(R.string.practice_wrong_loading);
        practiceWrongStartButton.setEnabled(false);
        practiceSpellingCountText.setText(R.string.spelling_loading);
        practiceSpellingStartButton.setEnabled(false);
        practiceRetryButton.setVisibility(View.GONE);
        databaseExecutor.execute(() -> {
            try {
                int wrongCount;
                int masteredCount;
                try (PracticeRepository repository =
                             new PracticeRepository(getApplicationContext())) {
                    wrongCount = repository.countWrongReviewCandidates(bookId);
                    masteredCount = repository.countMasteredWords(bookId);
                }
                mainHandler.post(() -> {
                    if (isCurrentPracticeRequest(requestId, bookCode)) {
                        applyPracticeCandidateCounts(wrongCount, masteredCount);
                    }
                });
            } catch (Exception error) {
                Log.e(TAG, "Unable to read practice candidate counts", error);
                mainHandler.post(() -> {
                    if (isCurrentPracticeRequest(requestId, bookCode)) {
                        showPracticeFailure();
                    }
                });
            }
        });
    }

    private void applyPracticeCandidateCounts(int wrongCount, int masteredCount) {
        practiceRetryButton.setVisibility(View.GONE);
        if (wrongCount > 0) {
            practiceWrongCountText.setText(getString(
                    R.string.practice_wrong_count_format, wrongCount));
            practiceWrongStartButton.setEnabled(true);
        } else {
            practiceWrongCountText.setText(R.string.practice_wrong_empty);
            practiceWrongStartButton.setEnabled(false);
        }
        if (masteredCount > 0) {
            practiceSpellingCountText.setText(getString(
                    R.string.practice_spelling_count_format, masteredCount));
            practiceSpellingStartButton.setEnabled(true);
        } else {
            practiceSpellingCountText.setText(R.string.practice_spelling_empty);
            practiceSpellingStartButton.setEnabled(false);
        }
    }

    private void showPracticeFailure() {
        practiceWrongCountText.setText(R.string.practice_load_failed);
        practiceWrongStartButton.setEnabled(false);
        practiceSpellingCountText.setText(R.string.practice_load_failed);
        practiceSpellingStartButton.setEnabled(false);
        practiceRetryButton.setVisibility(View.VISIBLE);
    }

    private boolean isCurrentPracticeRequest(int requestId, String bookCode) {
        return requestId == practiceRequestId
                && currentPage == PAGE_PRACTICE
                && bookCode.equals(appPreferences.getSelectedBookCode())
                && !isFinishing()
                && !isDestroyed();
    }

    private void openWrongReview() {
        WordBook selected = findBookByCode(appPreferences.getSelectedBookCode());
        if (selected == null) {
            return;
        }
        Intent intent = new Intent(this, WrongReviewActivity.class);
        intent.putExtra(WrongReviewActivity.EXTRA_BOOK_ID, selected.getId());
        startActivity(intent);
    }

    private void openSpellingPractice() {
        WordBook selected = findBookByCode(appPreferences.getSelectedBookCode());
        if (selected == null) {
            return;
        }
        Intent intent = new Intent(this, SpellingPracticeActivity.class);
        intent.putExtra(SpellingPracticeActivity.EXTRA_BOOK_ID, selected.getId());
        startActivity(intent);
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
                resetSearchForBookChange();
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
                    reconcileDailyGoal(selectedGoal);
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
                if (currentPage == PAGE_SETTINGS
                        || currentPage == PAGE_SEARCH
                        || currentPage == PAGE_STATISTICS
                        || currentPage == PAGE_PRACTICE) {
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
        searchContainer.setVisibility(View.GONE);
        statisticsContainer.setVisibility(View.GONE);
        practiceContainer.setVisibility(View.GONE);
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
        searchContainer.setVisibility(page == PAGE_SEARCH ? View.VISIBLE : View.GONE);
        statisticsContainer.setVisibility(page == PAGE_STATISTICS ? View.VISIBLE : View.GONE);
        practiceContainer.setVisibility(page == PAGE_PRACTICE ? View.VISIBLE : View.GONE);

        int selectedItemId = menuItemForPage(page);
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
        if (page == PAGE_SEARCH) {
            syncSearchPageForSelectedBook(selectedBook);
        }
        if (page == PAGE_STATISTICS) {
            refreshStatistics();
        } else {
            statisticsRequestId++;
        }
        if (page == PAGE_PRACTICE) {
            refreshPracticeCandidates();
        } else {
            practiceRequestId++;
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

    private void reconcileDailyGoal(int newGoal) {
        WordBook selectedBook = findBookByCode(appPreferences.getSelectedBookCode());
        if (selectedBook == null) {
            return;
        }

        final int requestId = ++goalChangeRequestId;
        progressRequestId++;
        startStudyButton.setEnabled(false);
        final long bookId = selectedBook.getId();
        final String finishedBookCode = selectedBook.getCode();
        final String today = LocalDate.now().toString();
        databaseExecutor.execute(() -> {
            try {
                LearningRepository repository = new LearningRepository(getApplicationContext());
                try {
                    repository.reconcileDailyCompletion(bookId, today, newGoal);
                } finally {
                    repository.close();
                }
                mainHandler.post(() -> {
                    if (!isCurrentGoalChange(requestId, finishedBookCode, newGoal)) {
                        return;
                    }
                    refreshCurrentBookState();
                });
            } catch (Exception error) {
                Log.e(TAG, "Unable to reconcile daily completion", error);
                mainHandler.post(() -> {
                    if (!isCurrentGoalChange(requestId, finishedBookCode, newGoal)) {
                        return;
                    }
                    refreshCurrentBookState();
                });
            }
        });
    }

    private boolean isCurrentGoalChange(int requestId, String bookCode, int dailyGoal) {
        return requestId == goalChangeRequestId
                && bookCode.equals(appPreferences.getSelectedBookCode())
                && dailyGoal == appPreferences.getDailyGoal()
                && !isFinishing()
                && !isDestroyed();
    }

    private void refreshCurrentBookState() {
        WordBook selected = findBookByCode(appPreferences.getSelectedBookCode());
        if (selected == null) {
            return;
        }

        final int requestId = ++progressRequestId;
        final String bookCode = selected.getCode();
        final long bookId = selected.getId();
        final int dailyGoal = appPreferences.getDailyGoal();
        final String today = LocalDate.now().toString();

        currentWordbookText.setText(selected.getName());
        startStudyButton.setEnabled(false);
        reviewButton.setVisibility(View.GONE);
        reviewButton.setEnabled(false);
        homeStudyMessage.setVisibility(View.GONE);
        homeStreakText.setText(R.string.home_streak_loading);
        homeProgressText.setText(R.string.home_progress_loading);
        homeEstimatedDaysText.setText(R.string.home_estimated_days_loading);
        homeTodayStatusText.setText(R.string.home_today_status_loading);
        homeTodayCountText.setText(R.string.home_today_count_loading);
        settingsProgressText.setText(R.string.home_progress_loading);

        databaseExecutor.execute(() -> {
            try {
                HomeDashboardState dashboard;
                LearningRepository repository = new LearningRepository(getApplicationContext());
                try {
                    dashboard = repository.getHomeDashboardState(bookId, today, dailyGoal);
                } finally {
                    repository.close();
                }
                mainHandler.post(() -> {
                    if (!isCurrentDashboardRequest(requestId, bookCode, dailyGoal)) {
                        return;
                    }
                    if (!today.equals(LocalDate.now().toString())) {
                        refreshCurrentBookState();
                        return;
                    }
                    applyDashboard(selected, dashboard);
                });
            } catch (Exception error) {
                Log.e(TAG, "Unable to read home dashboard", error);
                mainHandler.post(() -> {
                    if (!isCurrentDashboardRequest(requestId, bookCode, dailyGoal)) {
                        return;
                    }
                    if (!today.equals(LocalDate.now().toString())) {
                        refreshCurrentBookState();
                        return;
                    }
                    showDashboardLoadFailed();
                });
            }
        });
    }

    private boolean isCurrentDashboardRequest(int requestId, String bookCode, int dailyGoal) {
        return requestId == progressRequestId
                && bookCode.equals(appPreferences.getSelectedBookCode())
                && dailyGoal == appPreferences.getDailyGoal()
                && !isFinishing()
                && !isDestroyed();
    }

    private void applyDashboard(WordBook book, HomeDashboardState dashboard) {
        currentWordbookText.setText(book.getName());
        homeStreakText.setText(getString(R.string.home_streak_format, dashboard.getStreakDays()));
        String progressText = getString(
                R.string.book_mastery_progress_format,
                dashboard.getMasteredWords(),
                dashboard.getTotalWords());
        homeProgressText.setText(progressText);
        settingsProgressText.setText(progressText);

        if (dashboard.isBookFinished()) {
            homeEstimatedDaysText.setText(R.string.home_book_completed);
        } else {
            homeEstimatedDaysText.setText(getString(
                    R.string.home_estimated_days_format, dashboard.getRemainingDays()));
        }
        homeTodayStatusText.setText(dashboard.isTodayCompleted()
                ? R.string.home_today_done : R.string.home_today_not_done);
        homeTodayCountText.setText(getString(
                R.string.home_today_learned_format, dashboard.getTodayLearned()));

        startStudyButton.setText(R.string.start_study);
        boolean canStart = dashboard.getRemainingWords() > 0 || dashboard.hasActiveRound();
        startStudyButton.setEnabled(canStart && !studyLaunchInProgress);
        boolean canReview = dashboard.isTodayCompleted();
        reviewButton.setVisibility(canReview ? View.VISIBLE : View.GONE);
        reviewButton.setEnabled(canReview);
        if (canStart) {
            homeStudyMessage.setVisibility(View.GONE);
        } else {
            homeStudyMessage.setText(R.string.home_no_more_words);
            homeStudyMessage.setVisibility(View.VISIBLE);
        }
    }

    private void openReview() {
        WordBook selectedBook = findBookByCode(appPreferences.getSelectedBookCode());
        if (selectedBook == null) {
            return;
        }
        Intent intent = new Intent(this, ReviewActivity.class);
        intent.putExtra(ReviewActivity.EXTRA_BOOK_ID, selectedBook.getId());
        intent.putExtra(ReviewActivity.EXTRA_BOOK_NAME, selectedBook.getName());
        startActivity(intent);
    }

    private void showDashboardLoadFailed() {
        homeStreakText.setText(R.string.home_streak_loading);
        homeProgressText.setText(R.string.progress_load_failed);
        settingsProgressText.setText(R.string.progress_load_failed);
        homeEstimatedDaysText.setText("");
        homeTodayStatusText.setText("");
        homeTodayCountText.setText("");
        startStudyButton.setEnabled(false);
        reviewButton.setVisibility(View.GONE);
        reviewButton.setEnabled(false);
        homeStudyMessage.setVisibility(View.GONE);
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
        final int dailyGoal = appPreferences.getDailyGoal();
        databaseExecutor.execute(() -> {
            try {
                LearningRound round;
                LearningRepository repository = new LearningRepository(getApplicationContext());
                try {
                    round = repository.getOrCreateActiveRound(selectedBook.getId(), dailyGoal);
                } finally {
                    repository.close();
                }

                mainHandler.post(() -> {
                    if (requestId != studyRequestId || isFinishing() || isDestroyed()) {
                        return;
                    }
                    studyLaunchInProgress = false;
                    if (!bookCode.equals(appPreferences.getSelectedBookCode())) {
                        return;
                    }
                    if (round == null) {
                        Toast.makeText(this, R.string.study_no_words, Toast.LENGTH_SHORT).show();
                        refreshCurrentBookState();
                        return;
                    }

                    Intent intent = new Intent(MainActivity.this, StudyActivity.class);
                    intent.putExtra(StudyActivity.EXTRA_BOOK_ID, selectedBook.getId());
                    startActivity(intent);
                });
            } catch (Exception error) {
                Log.e(TAG, "Unable to start learning round", error);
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
        currentWordbookText.setText(book.getName());
        if (searchBookText != null) {
            searchBookText.setText(getString(R.string.search_book_format, book.getName()));
        }
        if (statisticsBookText != null) {
            statisticsBookText.setText(getString(R.string.statistics_book_format, book.getName()));
        }
        if (practiceBookText != null) {
            practiceBookText.setText(getString(R.string.practice_book_format, book.getName()));
        }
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
    }

    private void showError() {
        loadingContainer.setVisibility(View.GONE);
        errorText.setVisibility(View.VISIBLE);
        onboardingContainer.setVisibility(View.GONE);
        mainContainer.setVisibility(View.GONE);
        currentPage = PAGE_NONE;
        startStudyButton.setEnabled(false);
    }
}
