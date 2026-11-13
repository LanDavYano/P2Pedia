package com.itismob.s02.mco2.lgroup3.p2pedia;

import android.content.Intent;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.widget.ImageButton;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AppCompatActivity;

import com.google.android.material.button.MaterialButton;

/*
 * "Connecting to Google…" loading screen.
 *
 * TODO (Firebase): start the real Google / Facebook / Apple sign-in here.
 * For now it shows the loading screen for a moment, then explains that it is not connected yet.
 */
public class ConnectingActivity extends AppCompatActivity {

    public static final String PROVIDER_KEY = "PROVIDER_KEY";
    public static final String LETTER_KEY = "LETTER_KEY";
    public static final String DOMAIN_KEY = "DOMAIN_KEY";

    private static final long FAKE_WAIT_MS = 2500;

    private TextView tvProviderBadge, tvConnectingTitle, tvConnectingSubtitle, tvSecureDomain;
    private MaterialButton btnCancel;
    private ImageButton btnClose;

    private final Handler handler = new Handler(Looper.getMainLooper());
    private String provider;

    private final Runnable notReadyYet = () -> {
        Toast.makeText(ConnectingActivity.this,
                getString(R.string.connecting_not_ready, provider), Toast.LENGTH_LONG).show();
        finish();
    };

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_connecting);
        FormUtils.applyWindowInsets(findViewById(R.id.main));

        // Data from LoginOptionAdapter
        Intent intent = getIntent();
        this.provider = intent.getStringExtra(PROVIDER_KEY);
        String letter = intent.getStringExtra(LETTER_KEY);
        String domain = intent.getStringExtra(DOMAIN_KEY);

        // Instantiate the views
        this.tvProviderBadge = findViewById(R.id.tvProviderBadge);
        this.tvConnectingTitle = findViewById(R.id.tvConnectingTitle);
        this.tvConnectingSubtitle = findViewById(R.id.tvConnectingSubtitle);
        this.tvSecureDomain = findViewById(R.id.tvSecureDomain);
        this.btnCancel = findViewById(R.id.btnCancel);
        this.btnClose = findViewById(R.id.btnClose);

        tvProviderBadge.setText(letter);
        tvConnectingTitle.setText(getString(R.string.connecting_title, provider));
        tvConnectingSubtitle.setText(getString(R.string.connecting_subtitle, provider));
        tvSecureDomain.setText(getString(R.string.connecting_secure, domain));

        btnCancel.setOnClickListener(v -> finish());
        btnClose.setOnClickListener(v -> finish());

        handler.postDelayed(notReadyYet, FAKE_WAIT_MS);
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        handler.removeCallbacks(notReadyYet);
    }
}
