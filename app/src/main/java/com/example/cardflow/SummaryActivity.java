package com.example.cardflow;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.TextView;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

import com.google.android.material.button.MaterialButton;

public class SummaryActivity extends AppCompatActivity {

    public static final String EXTRA_TOTAL = "com.example.cardflow.extra.TOTAL";
    public static final String EXTRA_UNKNOWN = "com.example.cardflow.extra.UNKNOWN";
    public static final String EXTRA_UNCLEAR = "com.example.cardflow.extra.UNCLEAR";
    public static final String EXTRA_KNOWN = "com.example.cardflow.extra.KNOWN";

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_summary);
        applyWindowInsets(findViewById(R.id.summary_root));

        int total = Math.max(0, getIntent().getIntExtra(EXTRA_TOTAL, 0));
        int unknown = Math.max(0, getIntent().getIntExtra(EXTRA_UNKNOWN, 0));
        int unclear = Math.max(0, getIntent().getIntExtra(EXTRA_UNCLEAR, 0));
        int known = Math.max(0, getIntent().getIntExtra(EXTRA_KNOWN, 0));

        TextView totalText = findViewById(R.id.summary_total);
        TextView unknownText = findViewById(R.id.summary_unknown);
        TextView unclearText = findViewById(R.id.summary_unclear);
        TextView knownText = findViewById(R.id.summary_known);
        MaterialButton homeButton = findViewById(R.id.summary_home_button);

        totalText.setText(getString(R.string.summary_total_format, total));
        unknownText.setText(getString(R.string.summary_unknown_format, unknown));
        unclearText.setText(getString(R.string.summary_unclear_format, unclear));
        knownText.setText(getString(R.string.summary_known_format, known));

        homeButton.setOnClickListener(view -> goHome());
    }

    @SuppressWarnings("deprecation")
    @Override
    public void onBackPressed() {
        goHome();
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

    private void goHome() {
        Intent intent = new Intent(this, MainActivity.class);
        intent.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_SINGLE_TOP);
        startActivity(intent);
        finish();
    }
}