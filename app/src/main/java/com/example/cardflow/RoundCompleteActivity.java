package com.example.cardflow;

import android.content.Intent;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.util.Log;
import android.view.View;
import android.widget.ListView;
import android.widget.TextView;

import androidx.activity.EdgeToEdge;
import androidx.activity.OnBackPressedCallback;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

import com.google.android.material.button.MaterialButton;

import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class RoundCompleteActivity extends AppCompatActivity {

    public static final String EXTRA_ROUND_ID = "com.example.cardflow.extra.ROUND_ID";

    private static final String TAG = "RoundCompleteActivity";

    private final ExecutorService databaseExecutor = Executors.newSingleThreadExecutor();
    private final Handler mainHandler = new Handler(Looper.getMainLooper());

    private TextView statusText;
    private ListView listView;
    private RoundCompleteAdapter adapter;
    private int loadRequestId;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_round_complete);
        applyWindowInsets(findViewById(R.id.round_complete_root));

        statusText = findViewById(R.id.round_complete_status);
        listView = findViewById(R.id.round_complete_list);
        adapter = new RoundCompleteAdapter(this);
        listView.setAdapter(adapter);

        MaterialButton homeButton = findViewById(R.id.round_complete_home_button);
        homeButton.setOnClickListener(view -> goHome());

        getOnBackPressedDispatcher().addCallback(this, new OnBackPressedCallback(true) {
            @Override
            public void handleOnBackPressed() {
                goHome();
            }
        });

        loadRoundItems();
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

    private void loadRoundItems() {
        final long roundId = getIntent().getLongExtra(EXTRA_ROUND_ID, -1L);
        if (roundId <= 0) {
            showLoadFailure();
            return;
        }

        statusText.setText(R.string.round_complete_loading);
        statusText.setVisibility(View.VISIBLE);
        final int requestId = ++loadRequestId;
        databaseExecutor.execute(() -> {
            try {
                RoundSnapshot snapshot;
                LearningRepository repository = new LearningRepository(getApplicationContext());
                try {
                    snapshot = repository.getRoundSnapshot(roundId);
                } finally {
                    repository.close();
                }

                mainHandler.post(() -> {
                    if (requestId != loadRequestId || isFinishing() || isDestroyed()) {
                        return;
                    }
                    if (snapshot == null || snapshot.getItems().isEmpty()) {
                        showLoadFailure();
                        return;
                    }
                    adapter.setItems(snapshot.getItems());
                    statusText.setVisibility(View.GONE);
                });
            } catch (Exception error) {
                Log.e(TAG, "Unable to load completed round", error);
                mainHandler.post(() -> {
                    if (requestId == loadRequestId && !isFinishing() && !isDestroyed()) {
                        showLoadFailure();
                    }
                });
            }
        });
    }

    private void showLoadFailure() {
        statusText.setText(R.string.round_complete_load_failed);
        statusText.setVisibility(View.VISIBLE);
    }

    private void goHome() {
        Intent intent = new Intent(this, MainActivity.class);
        intent.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_SINGLE_TOP);
        startActivity(intent);
        finish();
    }
}