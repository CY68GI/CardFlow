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

import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class WeakWordsActivity extends AppCompatActivity {

    public static final String EXTRA_BOOK_ID = "com.example.cardflow.extra.WEAK_BOOK_ID";
    public static final String EXTRA_BOOK_NAME = "com.example.cardflow.extra.WEAK_BOOK_NAME";

    private static final String TAG = "WeakWordsActivity";

    private final ExecutorService databaseExecutor = Executors.newSingleThreadExecutor();
    private final Handler mainHandler = new Handler(Looper.getMainLooper());

    private TextView titleText;
    private ListView listView;
    private TextView emptyText;
    private int loadRequestId;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_weak_words);
        applyWindowInsets(findViewById(R.id.weak_words_root));
        bindViews();
        MaterialButton backButton = findViewById(R.id.weak_words_back_button);
        backButton.setOnClickListener(view -> finish());
    }

    @Override
    protected void onResume() {
        super.onResume();
        loadWeakWords();
    }

    @Override
    protected void onDestroy() {
        loadRequestId++;
        databaseExecutor.shutdownNow();
        mainHandler.removeCallbacksAndMessages(null);
        super.onDestroy();
    }

    private void bindViews() {
        titleText = findViewById(R.id.weak_words_title);
        listView = findViewById(R.id.weak_words_list);
        emptyText = findViewById(R.id.weak_words_empty);
    }

    private void loadWeakWords() {
        final long bookId = getIntent().getLongExtra(EXTRA_BOOK_ID, -1L);
        String extraName = getIntent().getStringExtra(EXTRA_BOOK_NAME);
        final String bookName = extraName == null ? "" : extraName.trim();
        if (bookId <= 0) {
            showLoadFailed(bookName);
            return;
        }

        showLoading(bookName);
        final int requestId = ++loadRequestId;
        databaseExecutor.execute(() -> {
            try {
                List<WeakWord> weakWords;
                CardFlowDatabaseHelper helper = new CardFlowDatabaseHelper(getApplicationContext());
                try {
                    weakWords = helper.getWeakWords(bookId);
                } finally {
                    helper.close();
                }
                mainHandler.post(() -> {
                    if (requestId != loadRequestId || isFinishing() || isDestroyed()) {
                        return;
                    }
                    showWeakWords(bookName, weakWords);
                });
            } catch (Exception error) {
                Log.e(TAG, "Unable to load weak words", error);
                mainHandler.post(() -> {
                    if (requestId == loadRequestId && !isFinishing() && !isDestroyed()) {
                        showLoadFailed(bookName);
                    }
                });
            }
        });
    }

    private void showLoading(String bookName) {
        titleText.setText(getString(R.string.weak_words_title_loading_format, bookName));
        listView.setAdapter(null);
        listView.setVisibility(View.GONE);
        emptyText.setText(R.string.weak_words_loading);
        emptyText.setVisibility(View.VISIBLE);
    }

    private void showWeakWords(String bookName, List<WeakWord> weakWords) {
        titleText.setText(getString(
                R.string.weak_words_title_format, bookName, weakWords.size()));
        if (weakWords.isEmpty()) {
            listView.setAdapter(null);
            listView.setVisibility(View.GONE);
            emptyText.setText(R.string.weak_words_empty);
            emptyText.setVisibility(View.VISIBLE);
            return;
        }
        emptyText.setVisibility(View.GONE);
        listView.setVisibility(View.VISIBLE);
        listView.setAdapter(new WeakWordAdapter(this, weakWords));
    }

    private void showLoadFailed(String bookName) {
        titleText.setText(getString(R.string.weak_words_title_loading_format, bookName));
        listView.setAdapter(null);
        listView.setVisibility(View.GONE);
        emptyText.setText(R.string.weak_words_load_failed);
        emptyText.setVisibility(View.VISIBLE);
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
}