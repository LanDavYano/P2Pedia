package com.itismob.s02.mco2.lgroup3.p2pedia;

import android.os.Bundle;
import android.widget.ImageButton;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import java.util.ArrayList;
import java.util.List;

/*
 * "Other ways to log in": a RecyclerView of Google / Facebook / Apple options.
 */
public class SocialLoginActivity extends AppCompatActivity {

    private RecyclerView rvLoginOptions;
    private ImageButton btnBack;
    private List<LoginOption> optionList;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_social_login);
        FormUtils.applyWindowInsets(findViewById(R.id.main));

        // Instantiate the views
        this.rvLoginOptions = findViewById(R.id.rvLoginOptions);
        this.btnBack = findViewById(R.id.btnBack);

        // Step 1. Get the data
        this.optionList = new ArrayList<>();
        optionList.add(new LoginOption("Google", "G", "accounts.google.com"));
        optionList.add(new LoginOption("Facebook", "f", "facebook.com"));
        optionList.add(new LoginOption("Apple", "A", "appleid.apple.com"));

        // Step 2-4. Layout manager + adapter
        rvLoginOptions.setLayoutManager(new LinearLayoutManager(this));
        rvLoginOptions.setAdapter(new LoginOptionAdapter(optionList));

        btnBack.setOnClickListener(v -> finish());
    }
}
