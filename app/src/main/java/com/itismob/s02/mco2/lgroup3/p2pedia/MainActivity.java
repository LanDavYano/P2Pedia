package com.itismob.s02.mco2.lgroup3.p2pedia;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.ImageButton;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.tabs.TabLayout;

import java.util.ArrayList;
import java.util.List;

public class MainActivity extends AppCompatActivity {

    private View container1;
    private View container2;
    private View container3;
    private View container4;

    private CardAdapter cardAdapter;
    private List<CardItem> terminalList;
    private List<CardItem> agencyList;

    // Profile tab (container4)
    private ProfileSection profileSection;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        // Only logged-in users can see the app; otherwise go to Log in
        if (new UserManager(this).getLoggedInUser() == null) {
            startActivity(new Intent(this, LoginActivity.class));
            finish();
            return;
        }

        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_main);
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main), (v, insets) -> {
            Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom);
            return insets;
        });

        // Initialize view containers
        container1 = findViewById(R.id.container1);
        container2 = findViewById(R.id.container2);
        container3 = findViewById(R.id.container3);
        container4 = findViewById(R.id.container4);

        // Initialize bottom navigation buttons
        ImageButton btnNavHome = findViewById(R.id.btn_navHome);
        ImageButton btnNavRoutes = findViewById(R.id.btn_navRoutes);
        ImageButton btnNavSaved = findViewById(R.id.btn_navSaved);
        ImageButton btnNavProfile = findViewById(R.id.btn_navProfile);

        // Set click listeners to switch between containers
        btnNavHome.setOnClickListener(v -> showContainer(1));
        btnNavRoutes.setOnClickListener(v -> showContainer(2));
        btnNavSaved.setOnClickListener(v -> showContainer(3));
        btnNavProfile.setOnClickListener(v -> showContainer(4));

        // Setup Terminals & Agencies RecyclerView and TabLayout in container2
        setupTerminalsAndAgenciesView();

        // Setup the Profile tab in container4
        profileSection = new ProfileSection(this, findViewById(R.id.layoutProfile));
    }

    @Override
    protected void onResume() {
        super.onResume();
        // Show the latest name / photo / discount after coming back from Edit profile or Discount
        if (profileSection != null) {
            profileSection.refresh();
        }
    }

    private void setupTerminalsAndAgenciesView() {
        // Sample Terminal items matching user's image
        terminalList = new ArrayList<>();
        terminalList.add(new CardItem("Parañaque Integrated Terminal Exchange (PITX)"));
        terminalList.add(new CardItem("One Ayala"));
        terminalList.add(new CardItem("TriNoma"));
        terminalList.add(new CardItem("Araneta City Bus Port (Cubao)"));
        terminalList.add(new CardItem("SM North EDSA Bus Terminal"));
        terminalList.add(new CardItem("Valenzuela Gateway Complex"));

        // Sample Agency items
        agencyList = new ArrayList<>();
        agencyList.add(new CardItem("placeholder 1"));
        agencyList.add(new CardItem("idk"));
        agencyList.add(new CardItem("MARCS BUSES"));
        agencyList.add(new CardItem("ZARATE CORP"));
        agencyList.add(new CardItem("FAJARDO EXPRESS"));
        agencyList.add(new CardItem("lancey"));

        RecyclerView rvCards = findViewById(R.id.rvCards);
        rvCards.setLayoutManager(new LinearLayoutManager(this));
        cardAdapter = new CardAdapter(terminalList);
        rvCards.setAdapter(cardAdapter);

        TabLayout tabLayout = findViewById(R.id.tabLayout);
        tabLayout.addOnTabSelectedListener(new TabLayout.OnTabSelectedListener() {
            @Override
            public void onTabSelected(TabLayout.Tab tab) {
                if (tab.getPosition() == 0) {
                    cardAdapter.updateData(terminalList);
                } else if (tab.getPosition() == 1) {
                    cardAdapter.updateData(agencyList);
                }
            }

            @Override
            public void onTabUnselected(TabLayout.Tab tab) {}

            @Override
            public void onTabReselected(TabLayout.Tab tab) {}
        });
    }

    private void showContainer(int containerNumber) {
        container1.setVisibility(containerNumber == 1 ? View.VISIBLE : View.GONE);
        container2.setVisibility(containerNumber == 2 ? View.VISIBLE : View.GONE);
        container3.setVisibility(containerNumber == 3 ? View.VISIBLE : View.GONE);
        container4.setVisibility(containerNumber == 4 ? View.VISIBLE : View.GONE);
    }
}