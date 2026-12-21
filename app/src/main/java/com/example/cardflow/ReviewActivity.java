package com.example.cardflow;

import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.util.Log;
import android.view.View;
import android.widget.ListView;
import android.widget.TextView;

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

public final class ReviewActivity extends AppCompatActivity {

    public static final String EXTRA_BOOK_ID = "com.example.cardflow.extra.REVIEW_BOOK_ID";
    public static final String EXTRA_BOOK_NAME = "com.example.cardflow.extra.REVIEW_BOOK_NAME";

    private static final String TAG = "ReviewActivity";

    private final ExecutorService databaseExecutor = Executors.newSingleThreadExecutor();
    private final Handler mainHandler = new Handler(Looper.getMainLooper());

    private TextView titleText;
    private TextView emptyText;
    private ListView listView;
    private LearnedWordAdapter adapter;
    private int loadRequestId;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_review);
        applyWindowInsets(findViewById(R.id.review_root));

        titleText = findViewById(R.id.review_title);
        emptyText = findViewById(R.id.review_empty_text);
        listView = findViewById(R.id.review_list);
        adapter = new LearnedWordAdapter(this);
        listView.setAdapter(adapter);

        MaterialButton backButton = findViewById(R.id.review_back_button);
        backButton.setOnClickListener(view -> finish());
    }

    @Override
    protected void onResume() {
        super.onResume();
        loadReviewWords();
    }

    @Override
    protected void onDestroy() {
        loadRequestId++;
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

    private void loadReviewWords() {
        final long bookId = getIntent().getLongExtra(EXTRA_BOOK_ID, -1L);
        String extraName = getIntent().getStringExtra(EXTRA_BOOK_NAME);
        final String bookName = extraName == null || extraName.trim().isEmpty()
                ? getString(R.string.app_name)
                : extraName.trim();
        showLoading(bookName);
        if (bookId <= 0) {
            showLoadFailure(bookName);
            return;
        }

        final int requestId = ++loadRequestId;
        databaseExecutor.execute(() -> {
            try {
                List<LearnedWordItem> items;
                LearningRepository repository = new LearningRepository(getApplicationContext());
                try {
                    items = repository.getLearnedReviewWords(bookId);
                } finally {
                    repository.close();
                }

                mainHandler.post(() -> {
                    if (!isCurrentRequest(requestId)) {
                        return;
                    }
                    if (items.isEmpty()) {
                        showEmpty(bookName);
                    } else {
                        showItems(bookName, items);
                    }
                });
            } catch (Exception error) {
                Log.e(TAG, "Unable to load learned review words", error);
                mainHandler.post(() -> {
                    if (isCurrentRequest(requestId)) {
                        showLoadFailure(bookName);
                    }
                });
            }
        });
    }

    private void showLoading(String bookName) {
        titleText.setText(getString(R.string.review_title_loading_format, bookName));
        emptyText.setText(R.string.review_loading);
        emptyText.setVisibility(View.VISIBLE);
        listView.setVisibility(View.GONE);
    }

    private void showEmpty(String bookName) {
        adapter.setItems(Collections.emptyList());
        titleText.setText(getString(R.string.review_title_format, bookName, 0));
        emptyText.setText(R.string.review_empty);
        emptyText.setVisibility(View.VISIBLE);
        listView.setVisibility(View.GONE);
    }

    private void showItems(String bookName, List<LearnedWordItem> items) {
        adapter.setItems(items);
        titleText.setText(getString(R.string.review_title_format, bookName, items.size()));
        emptyText.setVisibility(View.GONE);
        listView.setVisibility(View.VISIBLE);
        if (listView.getFirstVisiblePosition() != 0) {
            listView.setSelection(0);
        }
    }

    private void showLoadFailure(String bookName) {
        adapter.setItems(Collections.emptyList());
        titleText.setText(getString(R.string.review_title_loading_format, bookName));
        emptyText.setText(R.string.review_load_failed);
        emptyText.setVisibility(View.VISIBLE);
        listView.setVisibility(View.GONE);
    }

    private boolean isCurrentRequest(int requestId) {
        return requestId == loadRequestId && !isFinishing() && !isDestroyed();
    }
}