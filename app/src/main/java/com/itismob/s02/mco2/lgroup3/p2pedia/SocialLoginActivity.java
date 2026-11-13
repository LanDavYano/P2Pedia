package com.itismob.s02.mco2.lgroup3.p2pedia;

import android.os.Bundle;
import android.widget.ImageButton;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import java.util.ArrayList;

/*
 * "Other ways to log in": a RecyclerView of Google / Facebook / Apple options.
 */
public class SocialLoginActivity extends AppCompatActivity {

    private RecyclerView rvLoginOptions;
    private ImageButton btnBack;
    private ArrayList<LoginOption> optionList;
    private LoginOptionAdapter loginOptionAdapter;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_social_login);
        FormUtils.applyWindowInsets(findViewById(R.id.main));

        // Step 1. Get the data
        this.optionList = DataHelper.loadLoginOptions();

        // Step 2. Find the views
        this.rvLoginOptions = findViewById(R.id.rvLoginOptions);
        this.btnBack = findViewById(R.id.btnBack);

        // Step 3. Tell how it arranges the rows
        this.rvLoginOptions.setLayoutManager(new LinearLayoutManager(this));

        // Step 4. Give the adapter
        this.loginOptionAdapter = new LoginOptionAdapter(this.optionList);
        this.rvLoginOptions.setAdapter(this.loginOptionAdapter);

        btnBack.setOnClickListener(v -> finish());
    }
}
