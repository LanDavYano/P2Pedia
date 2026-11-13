package com.itismob.s02.mco2.lgroup3.p2pedia;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.ImageButton;
import android.widget.LinearLayout;
import android.widget.TextView;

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

    private ProfileSection profileSection;

    private boolean openedRouteListFromHome = false;
    private boolean openedMapDetailFromHome = false;

    private CardAdapter cardAdapter;
    private RouteAdapter routeAdapter;
    private List<CardItem> terminalList;
    private List<CardItem> agencyList;

    private View layoutTerminalsAgencies;
    private View layoutRouteList;
    private View layoutRouteMapDetail;
    private TextView tvRouteListHeader;

    private TextView tvMapRouteTitle;
    private TextView tvDir1Title;
    private TextView tvDir1Hours;
    private LinearLayout llDir1Times;
    private TextView tvDir2Title;
    private TextView tvDir2Hours;
    private LinearLayout llDir2Times;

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
        btnNavRoutes.setOnClickListener(v -> {
            if (openedRouteListFromHome || openedMapDetailFromHome) {
                openedRouteListFromHome = false;
                openedMapDetailFromHome = false;
                layoutRouteList.setVisibility(View.GONE);
                layoutRouteMapDetail.setVisibility(View.GONE);
                layoutTerminalsAgencies.setVisibility(View.VISIBLE);
            }
            showContainer(2);
        });
        btnNavSaved.setOnClickListener(v -> showContainer(3));
        btnNavProfile.setOnClickListener(v -> showContainer(4));

        // Setup Terminals, Agencies, Route list, and Map/Schedule views
        setupTerminalsAndAgenciesView();

        // Setup the Home tab in container1
        new HomeSection(this, findViewById(R.id.layoutHome), new HomeSection.OnHomeNavigationListener() {
            @Override
            public void onOpenRouteDetail(RouteItem routeItem) {
                openedMapDetailFromHome = true;
                openedRouteListFromHome = false;
                layoutTerminalsAgencies.setVisibility(View.GONE);
                layoutRouteList.setVisibility(View.GONE);
                showContainer(2);
                openMapAndScheduleDetail(routeItem);
            }

            @Override
            public void onOpenTerminalRoutes(String terminalName) {
                openedRouteListFromHome = true;
                openedMapDetailFromHome = false;
                layoutTerminalsAgencies.setVisibility(View.GONE);
                layoutRouteMapDetail.setVisibility(View.GONE);
                showContainer(2);
                openRouteDetails(terminalName);
            }
        });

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
        layoutTerminalsAgencies = findViewById(R.id.layoutTerminalsAgencies);
        layoutRouteList = findViewById(R.id.layoutRouteList);
        layoutRouteMapDetail = findViewById(R.id.layoutRouteMapDetail);

        tvRouteListHeader = findViewById(R.id.tvRouteListHeader);
        ImageButton btnBackToTerminals = findViewById(R.id.btnBackToTerminals);

        tvMapRouteTitle = findViewById(R.id.tvMapRouteTitle);
        ImageButton btnBackToRouteListMap = findViewById(R.id.btnBackToRouteListMap);
        tvDir1Title = findViewById(R.id.tvDir1Title);
        tvDir1Hours = findViewById(R.id.tvDir1Hours);
        llDir1Times = findViewById(R.id.llDir1Times);
        tvDir2Title = findViewById(R.id.tvDir2Title);
        tvDir2Hours = findViewById(R.id.tvDir2Hours);
        llDir2Times = findViewById(R.id.llDir2Times);

        // Sample Terminal items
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

        // Route RecyclerView setup with click listener to open Map & Schedule Detail view
        RecyclerView rvRoutesList = findViewById(R.id.rvRoutesList);
        rvRoutesList.setLayoutManager(new LinearLayoutManager(this));
        routeAdapter = new RouteAdapter(new ArrayList<>(), this::openMapAndScheduleDetail);
        rvRoutesList.setAdapter(routeAdapter);

        // Main Cards RecyclerView setup
        RecyclerView rvCards = findViewById(R.id.rvCards);
        rvCards.setLayoutManager(new LinearLayoutManager(this));
        cardAdapter = new CardAdapter(terminalList, item -> openRouteDetails(item.getTitle()));
        rvCards.setAdapter(cardAdapter);

        // Tab selection listener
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

        // Back button listener: Route list -> Home OR Terminals list
        btnBackToTerminals.setOnClickListener(v -> {
            layoutRouteList.setVisibility(View.GONE);
            layoutTerminalsAgencies.setVisibility(View.VISIBLE);
            if (openedRouteListFromHome) {
                openedRouteListFromHome = false;
                showContainer(1);
            }
        });

        // Back button listener: Map detail -> Home OR Route list
        btnBackToRouteListMap.setOnClickListener(v -> {
            layoutRouteMapDetail.setVisibility(View.GONE);
            if (openedMapDetailFromHome) {
                openedMapDetailFromHome = false;
                layoutTerminalsAgencies.setVisibility(View.VISIBLE);
                showContainer(1);
            } else {
                layoutRouteList.setVisibility(View.VISIBLE);
            }
        });
    }

    private void openRouteDetails(String title) {
        tvRouteListHeader.setText(title);
        routeAdapter.updateData(getSampleRoutesForTitle(title));
        layoutTerminalsAgencies.setVisibility(View.GONE);
        layoutRouteList.setVisibility(View.VISIBLE);
    }

    private void openMapAndScheduleDetail(RouteItem routeItem) {
        tvMapRouteTitle.setText(routeItem.getRouteName());

        String[] parts = routeItem.getRouteName().split(" to ");
        String dir1Name = routeItem.getRouteName();
        String dir2Name = parts.length == 2 ? parts[1] + " - " + parts[0] : routeItem.getRouteName() + " (Return)";

        tvDir1Title.setText(dir1Name);
        tvDir1Hours.setText("05:30 AM - 09:30 PM");

        tvDir2Title.setText(dir2Name);
        tvDir2Hours.setText("06:30 AM - 10:00 PM");

        String[] dir1Times = {
            "05:30 AM", "06:00 AM", "06:30 AM", "07:00 AM", "07:30 AM", "08:00 AM", "08:30 AM", "09:00 AM", "09:30 AM"
        };
        String[] dir2Times = {
            "06:30 AM", "07:00 AM", "07:30 AM", "08:00 AM", "08:30 AM", "09:00 AM", "09:30 AM", "10:00 AM"
        };

        populateScheduleTimes(llDir1Times, dir1Times);
        populateScheduleTimes(llDir2Times, dir2Times);

        layoutRouteList.setVisibility(View.GONE);
        layoutRouteMapDetail.setVisibility(View.VISIBLE);
    }

    private void populateScheduleTimes(LinearLayout container, String[] times) {
        container.removeAllViews();
        int pxPadding = dpToPx(8);
        for (int i = 0; i < times.length; i++) {
            TextView timeTv = new TextView(this);
            timeTv.setText(times[i]);
            timeTv.setTextSize(14);
            timeTv.setTextColor(0xFF000000);
            timeTv.setPadding(pxPadding, pxPadding, pxPadding, pxPadding);
            if (i % 2 == 0) {
                timeTv.setBackgroundColor(0xFFF9F9F9);
            } else {
                timeTv.setBackgroundColor(0xFFFFFFFF);
            }
            container.addView(timeTv);
        }
    }

    private int dpToPx(int dp) {
        float density = getResources().getDisplayMetrics().density;
        return Math.round(dp * density);
    }

    private List<RouteItem> getSampleRoutesForTitle(String title) {
        List<RouteItem> routes = new ArrayList<>();

        if (title.contains("PITX") || title.contains("Parañaque")) {
            routes.add(new RouteItem("PITX to Alabang", "100 pesos, 80 pesos student/pwd", "ETA: 30-40 minutes", "Next trip: 5:30 PM"));
            routes.add(new RouteItem("PITX to BGC (Market Market)", "75 pesos, 60 pesos student/pwd", "ETA: 45-60 minutes", "Next trip: 5:45 PM"));
            routes.add(new RouteItem("PITX to Lawton / Plaza Manila", "50 pesos, 40 pesos student/pwd", "ETA: 25-35 minutes", "Next trip: 6:00 PM"));
            routes.add(new RouteItem("PITX to Naic / Cavite", "110 pesos, 88 pesos student/pwd", "ETA: 50-70 minutes", "Next trip: 6:15 PM"));
        } else if (title.contains("Ayala")) {
            routes.add(new RouteItem("One Ayala to Alabang", "80 pesos, 64 pesos student/pwd", "ETA: 25-35 minutes", "Next trip: 5:25 PM"));
            routes.add(new RouteItem("One Ayala to Santa Rosa (Nuvali)", "120 pesos, 96 pesos student/pwd", "ETA: 40-50 minutes", "Next trip: 5:40 PM"));
            routes.add(new RouteItem("One Ayala to Biñan", "105 pesos, 84 pesos student/pwd", "ETA: 35-45 minutes", "Next trip: 5:50 PM"));
            routes.add(new RouteItem("One Ayala to Pacita", "95 pesos, 76 pesos student/pwd", "ETA: 30-40 minutes", "Next trip: 6:05 PM"));
        } else if (title.contains("TriNoma")) {
            routes.add(new RouteItem("TriNoma to Clark Airport", "250 pesos, 200 pesos student/pwd", "ETA: 90-120 minutes", "Next trip: 6:00 PM"));
            routes.add(new RouteItem("TriNoma to SM Fairview", "45 pesos, 36 pesos student/pwd", "ETA: 30-40 minutes", "Next trip: 5:30 PM"));
            routes.add(new RouteItem("TriNoma to Malolos", "130 pesos, 104 pesos student/pwd", "ETA: 60-75 minutes", "Next trip: 6:15 PM"));
        } else {
            routes.add(new RouteItem("Alabang Town Center to Greenbelt 1", "100 pesos, 80 pesos student/pwd", "ETA: 30-40 minutes", "Next trip: 5:30 PM"));
            routes.add(new RouteItem("Express Route 2", "120 pesos, 96 pesos student/pwd", "ETA: 40-50 minutes", "Next trip: 5:45 PM"));
            routes.add(new RouteItem("Local Route 3", "45 pesos, 36 pesos student/pwd", "ETA: 20-30 minutes", "Next trip: 6:00 PM"));
        }

        return routes;
    }

    private void showContainer(int containerNumber) {
        container1.setVisibility(containerNumber == 1 ? View.VISIBLE : View.GONE);
        container2.setVisibility(containerNumber == 2 ? View.VISIBLE : View.GONE);
        container3.setVisibility(containerNumber == 3 ? View.VISIBLE : View.GONE);
        container4.setVisibility(containerNumber == 4 ? View.VISIBLE : View.GONE);
    }
}