package com.itismob.s02.mco2.lgroup3.p2pedia;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.ImageButton;
import android.content.res.ColorStateList;
import androidx.activity.OnBackPressedCallback;
import androidx.annotation.NonNull;
import androidx.core.content.ContextCompat;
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
    private int activeContainer = 1;
    private HomeSection homeSection;
    private SavedRouteAdapter savedRouteAdapter;
    private RoutePreviewState routePreview;
    private SelectedRouteSection selectedRouteSection;
    private OnBackPressedCallback navigationBack;

    private CardAdapter cardAdapter;
    private RouteAdapter routeAdapter;
    private List<CardItem> terminalList;
    private List<CardItem> agencyList;

    private View layoutTerminalsAgencies;
    private View layoutRouteList;
    private View layoutRouteMapDetail;
    private TextView tvRouteListHeader;


    @Override
    protected void onCreate(Bundle savedInstanceState) {

        super.onCreate(savedInstanceState);

        // Only logged-in users can see the app; otherwise go to Log in.
        // (The Profile tab also checks the session in the database and logs out if it expired.)
        if (!new UserManager(this).hasSession()) {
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

        btnNavHome.setOnClickListener(v -> showContainer(1));
        btnNavRoutes.setOnClickListener(v -> {
            if (openedRouteListFromHome) {
                openedRouteListFromHome = false;
                layoutRouteList.setVisibility(View.GONE);
                layoutTerminalsAgencies.setVisibility(View.VISIBLE);
            }
            showContainer(2);
        });
        btnNavSaved.setOnClickListener(v -> showContainer(3));
        btnNavProfile.setOnClickListener(v -> showContainer(4));

        routePreview = new RoutePreviewState(savedInstanceState == null ? null
                : savedInstanceState.getBundle("routePreview"));
        // Setup Terminals, Agencies, Route list, and Map/Schedule views
        setupTerminalsAndAgenciesView();

        // Setup the Home tab in container1
        homeSection = new HomeSection(this, findViewById(R.id.layoutHome), new HomeSection.OnHomeNavigationListener() {
            @Override
            public void onOpenRouteDetail(RouteItem routeItem) {
                openMapAndScheduleDetail(routeItem);
            }

            @Override
            public void onOpenTerminalRoutes(String terminalName) {
                openedRouteListFromHome = true;
                layoutTerminalsAgencies.setVisibility(View.GONE);
                layoutRouteMapDetail.setVisibility(View.GONE);
                showContainer(2);
                openRouteDetails(terminalName);
            }
        });

        // Setup the Profile tab in container4
        profileSection = new ProfileSection(this, findViewById(R.id.layoutProfile));
        RecyclerView savedList = findViewById(R.id.rvSavedRoutes);
        savedList.setLayoutManager(new LinearLayoutManager(this));
        savedRouteAdapter = new SavedRouteAdapter(routePreview.getSaved(), this::openMapAndScheduleDetail);
        savedList.setAdapter(savedRouteAdapter);
        findViewById(R.id.btnBrowseSavedRoutes).setOnClickListener(v -> {
            openedRouteListFromHome = false;
            layoutRouteList.setVisibility(View.GONE);
            layoutTerminalsAgencies.setVisibility(View.VISIBLE);
            showContainer(2);
        });
        findViewById(R.id.btnViewAllSaved).setOnClickListener(v -> showContainer(3));
        selectedRouteSection = new SelectedRouteSection(layoutRouteMapDetail, routePreview,
                this::navigateBack, this::refreshSavedRoutes);
        refreshSavedRoutes();

        UserManager userManager = new UserManager(this);
        userManager.getLoggedInUser(user -> {
            if (user != null) {
                routePreview.setUsername(user.getUsername());
                userManager.getSavedRoutes(user.getUsername(), routes -> {
                    if (savedInstanceState == null) {
                        routePreview.setSavedRoutes(routes);
                    }
                    refreshSavedRoutes();
                });
            }
        });

        navigationBack = new OnBackPressedCallback(false) {
            @Override public void handleOnBackPressed() { navigateBack(); }
        };
        getOnBackPressedDispatcher().addCallback(this, navigationBack);

        if (savedInstanceState != null) {
            TabLayout browseTabs = findViewById(R.id.tabLayout);
            browseTabs.selectTab(browseTabs.getTabAt(savedInstanceState.getInt("browseTab")));
            String listTitle = savedInstanceState.getString("listTitle");
            if (listTitle != null) openRouteDetails(listTitle);
            openedRouteListFromHome = savedInstanceState.getBoolean("listFromHome");
            showContainer(savedInstanceState.getInt("activeContainer", 1));
            Bundle detail = savedInstanceState.getBundle("selectedRoute");
            if (detail != null) {
                selectedRouteSection.bind(RoutePreviewState.readRoute(detail.getBundle("route")), detail);
                layoutRouteMapDetail.setVisibility(View.VISIBLE);
            }
        } else {
            showContainer(1);
        }
        updateBackNavigation();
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

        // Sample Terminal items
        terminalList = new ArrayList<>();
        terminalList.add(new CardItem("Parañaque Integrated Terminal Exchange (PITX)"));
        terminalList.add(new CardItem("One Ayala"));
        terminalList.add(new CardItem("TriNoma"));
        terminalList.add(new CardItem("Araneta City Bus Port (Cubao)"));
        terminalList.add(new CardItem("SM North EDSA Bus Terminal"));

        // Sample Agency items
        agencyList = new ArrayList<>();
        agencyList.add(new CardItem("RRCG Transport"));
        agencyList.add(new CardItem("UBE Express"));
        agencyList.add(new CardItem("Genesis Transport Service Inc."));
        agencyList.add(new CardItem("Precious Grace Transport"));
        agencyList.add(new CardItem("MetroExpress Connect"));
        agencyList.add(new CardItem("San Agustin Transport"));
        agencyList.add(new CardItem("TAS Trans"));
        agencyList.add(new CardItem("Jac Liner"));
        agencyList.add(new CardItem("DLTBCo"));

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

        btnBackToTerminals.setOnClickListener(v -> navigateBack());
    }

    private void openRouteDetails(String title) {
        tvRouteListHeader.setText(title);
        routeAdapter.updateData(getSampleRoutesForTitle(title));
        layoutTerminalsAgencies.setVisibility(View.GONE);
        layoutRouteList.setVisibility(View.VISIBLE);
        updateBackNavigation();
    }

    private void openMapAndScheduleDetail(RouteItem routeItem) {
        selectedRouteSection.bind(routeItem, null);
        layoutRouteMapDetail.setVisibility(View.VISIBLE);
        updateBackNavigation();
    }

    private void refreshSavedRoutes() {
        List<RouteItem> saved = routePreview.getSaved();
        savedRouteAdapter.updateData(saved);
        homeSection.updateSavedRoutes(saved);
        ((TextView) findViewById(R.id.tvSavedCount)).setText(getResources()
                .getQuantityString(R.plurals.saved_route_count, saved.size(), saved.size()));
        findViewById(R.id.rvSavedRoutes).setVisibility(saved.isEmpty() ? View.GONE : View.VISIBLE);
        findViewById(R.id.savedEmptyState).setVisibility(saved.isEmpty() ? View.VISIBLE : View.GONE);
    }

    private void navigateBack() {
        if (layoutRouteMapDetail.getVisibility() == View.VISIBLE) {
            layoutRouteMapDetail.setVisibility(View.GONE);
        } else if (activeContainer == 2 && layoutRouteList.getVisibility() == View.VISIBLE) {
            layoutRouteList.setVisibility(View.GONE);
            layoutTerminalsAgencies.setVisibility(View.VISIBLE);
            if (openedRouteListFromHome) {
                openedRouteListFromHome = false;
                showContainer(1);
            }
        } else {
            showContainer(1);
        }
        updateBackNavigation();
    }

    private void updateBackNavigation() {
        if (layoutRouteMapDetail != null) {
            int accessibility = layoutRouteMapDetail.getVisibility() == View.VISIBLE
                    ? View.IMPORTANT_FOR_ACCESSIBILITY_NO_HIDE_DESCENDANTS
                    : View.IMPORTANT_FOR_ACCESSIBILITY_AUTO;
            for (View container : new View[]{container1, container2, container3, container4}) {
                container.setImportantForAccessibility(accessibility);
            }
        }
        if (navigationBack != null) {
            navigationBack.setEnabled(layoutRouteMapDetail.getVisibility() == View.VISIBLE
                    || activeContainer != 1);
        }
    }

    @Override
    protected void onSaveInstanceState(@NonNull Bundle outState) {
        super.onSaveInstanceState(outState);
        if (routePreview == null) return;
        outState.putBundle("routePreview", routePreview.toBundle());
        outState.putInt("activeContainer", activeContainer);
        outState.putBoolean("listFromHome", openedRouteListFromHome);
        outState.putInt("browseTab", ((TabLayout) findViewById(R.id.tabLayout)).getSelectedTabPosition());
        if (layoutRouteList.getVisibility() == View.VISIBLE) {
            outState.putString("listTitle", tvRouteListHeader.getText().toString());
        }
        if (layoutRouteMapDetail.getVisibility() == View.VISIBLE) {
            outState.putBundle("selectedRoute", selectedRouteSection.saveState());
        }
    }

    private List<RouteItem> getSampleRoutesForTitle(String title) {
        List<RouteItem> routes = new ArrayList<>();

        if (title.contains("PITX") || title.contains("Parañaque")) {
            routes.add(new RouteItem("PITX to Alabang", "100 pesos, 80 pesos student/pwd", "ETA: 30-40 minutes", "Next trip: 5:30 PM", "RRCG Transport"));
            routes.add(new RouteItem("PITX to BGC (Market Market)", "75 pesos, 60 pesos student/pwd", "ETA: 45-60 minutes", "Next trip: 5:45 PM", "MetroExpress Connect"));
            routes.add(new RouteItem("PITX to Lawton / Plaza Manila", "50 pesos, 40 pesos student/pwd", "ETA: 25-35 minutes", "Next trip: 6:00 PM", "San Agustin Transport"));
            routes.add(new RouteItem("PITX to Naic / Cavite", "110 pesos, 88 pesos student/pwd", "ETA: 50-70 minutes", "Next trip: 6:15 PM", "San Agustin Transport"));
        } else if (title.contains("Ayala")) {
            routes.add(new RouteItem("One Ayala to Alabang", "80 pesos, 64 pesos student/pwd", "ETA: 25-35 minutes", "Next trip: 5:25 PM", "RRCG Transport"));
            routes.add(new RouteItem("One Ayala to Santa Rosa (Nuvali)", "120 pesos, 96 pesos student/pwd", "ETA: 40-50 minutes", "Next trip: 5:40 PM", "TAS Trans"));
            routes.add(new RouteItem("One Ayala to Biñan", "105 pesos, 84 pesos student/pwd", "ETA: 35-45 minutes", "Next trip: 5:50 PM", "Jac Liner"));
            routes.add(new RouteItem("One Ayala to Pacita", "95 pesos, 76 pesos student/pwd", "ETA: 30-40 minutes", "Next trip: 6:05 PM", "DLTBCo"));
        } else if (title.contains("TriNoma")) {
            routes.add(new RouteItem("TriNoma to Clark Airport", "250 pesos, 200 pesos student/pwd", "ETA: 90-120 minutes", "Next trip: 6:00 PM", "Genesis Transport Service Inc."));
            routes.add(new RouteItem("TriNoma to SM Fairview", "45 pesos, 36 pesos student/pwd", "ETA: 30-40 minutes", "Next trip: 5:30 PM", "Precious Grace Transport"));
            routes.add(new RouteItem("TriNoma to Malolos", "130 pesos, 104 pesos student/pwd", "ETA: 60-75 minutes", "Next trip: 6:15 PM", "Precious Grace Transport"));
        } else if (title.contains("SM North")) {
            routes.add(new RouteItem("SM North EDSA to Balagtas", "110 pesos, 88 pesos student/pwd", "ETA: 45-60 minutes", "Next trip: 5:30 PM", "Precious Grace Transport"));
            routes.add(new RouteItem("SM North EDSA to Pandi, Bulacan", "120 pesos, 96 pesos student/pwd", "ETA: 50-65 minutes", "Next trip: 5:45 PM", "Precious Grace Transport"));
            routes.add(new RouteItem("SM North EDSA to Malolos, Bulacan", "130 pesos, 104 pesos student/pwd", "ETA: 60-75 minutes", "Next trip: 6:00 PM", "Precious Grace Transport"));
        } else if (title.contains("Araneta") || title.contains("Cubao")) {
            routes.add(new RouteItem("Araneta City Bus Port to NAIA", "150 pesos, 120 pesos student/pwd", "ETA: 45-60 minutes", "Next trip: 5:30 PM", "UBE Express"));
        } else if (title.contains("RRCG")) {
            routes.add(new RouteItem("One Ayala to Alabang", "80 pesos, 64 pesos student/pwd", "ETA: 25-35 minutes", "Next trip: 5:25 PM", "RRCG Transport"));
            routes.add(new RouteItem("PITX to Alabang", "100 pesos, 80 pesos student/pwd", "ETA: 30-40 minutes", "Next trip: 5:30 PM", "RRCG Transport"));
        } else if (title.contains("UBE")) {
            routes.add(new RouteItem("Araneta City Bus Port to NAIA", "150 pesos, 120 pesos student/pwd", "ETA: 45-60 minutes", "Next trip: 5:30 PM", "UBE Express"));
        } else if (title.contains("Genesis")) {
            routes.add(new RouteItem("TriNoma to Clark Airport", "250 pesos, 200 pesos student/pwd", "ETA: 90-120 minutes", "Next trip: 6:00 PM", "Genesis Transport Service Inc."));
        } else if (title.contains("Precious Grace")) {
            routes.add(new RouteItem("SM North EDSA to Balagtas", "110 pesos, 88 pesos student/pwd", "ETA: 45-60 minutes", "Next trip: 5:30 PM", "Precious Grace Transport"));
            routes.add(new RouteItem("SM North EDSA to Pandi, Bulacan", "120 pesos, 96 pesos student/pwd", "ETA: 50-65 minutes", "Next trip: 5:45 PM", "Precious Grace Transport"));
            routes.add(new RouteItem("SM North EDSA to Malolos, Bulacan", "130 pesos, 104 pesos student/pwd", "ETA: 60-75 minutes", "Next trip: 6:00 PM", "Precious Grace Transport"));
            routes.add(new RouteItem("TriNoma to SM Fairview", "45 pesos, 36 pesos student/pwd", "ETA: 30-40 minutes", "Next trip: 5:30 PM", "Precious Grace Transport"));
        } else if (title.contains("MetroExpress")) {
            routes.add(new RouteItem("PITX to BGC (Market Market)", "75 pesos, 60 pesos student/pwd", "ETA: 45-60 minutes", "Next trip: 5:45 PM", "MetroExpress Connect"));
        } else if (title.contains("San Agustin")) {
            routes.add(new RouteItem("PITX to Lawton / Plaza Manila", "50 pesos, 40 pesos student/pwd", "ETA: 25-35 minutes", "Next trip: 6:00 PM", "San Agustin Transport"));
            routes.add(new RouteItem("PITX to Naic / Cavite", "110 pesos, 88 pesos student/pwd", "ETA: 50-70 minutes", "Next trip: 6:15 PM", "San Agustin Transport"));
        } else if (title.contains("TAS Trans")) {
            routes.add(new RouteItem("One Ayala to Santa Rosa (Nuvali)", "120 pesos, 96 pesos student/pwd", "ETA: 40-50 minutes", "Next trip: 5:40 PM", "TAS Trans"));
        } else if (title.contains("Jac Liner")) {
            routes.add(new RouteItem("One Ayala to Biñan", "105 pesos, 84 pesos student/pwd", "ETA: 35-45 minutes", "Next trip: 5:50 PM", "Jac Liner"));
        } else if (title.contains("DLTBCo")) {
            routes.add(new RouteItem("One Ayala to Pacita", "95 pesos, 76 pesos student/pwd", "ETA: 30-40 minutes", "Next trip: 6:05 PM", "DLTBCo"));
        } else {
            routes.add(new RouteItem("Alabang Town Center to Greenbelt 1", "100 pesos, 80 pesos student/pwd", "ETA: 30-40 minutes", "Next trip: 5:30 PM", title));
        }

        return routes;
    }

    private void showContainer(int containerNumber) {
        activeContainer = containerNumber;
        if (layoutRouteMapDetail != null) layoutRouteMapDetail.setVisibility(View.GONE);
        container1.setVisibility(containerNumber == 1 ? View.VISIBLE : View.GONE);
        container2.setVisibility(containerNumber == 2 ? View.VISIBLE : View.GONE);
        container3.setVisibility(containerNumber == 3 ? View.VISIBLE : View.GONE);
        container4.setVisibility(containerNumber == 4 ? View.VISIBLE : View.GONE);
        int[] buttons = {R.id.btn_navHome, R.id.btn_navRoutes, R.id.btn_navSaved, R.id.btn_navProfile};
        for (int i = 0; i < buttons.length; i++) {
            ImageButton button = findViewById(buttons[i]);
            boolean selected = i + 1 == containerNumber;
            button.setSelected(selected);
            button.setImageTintList(ColorStateList.valueOf(ContextCompat.getColor(this,
                    selected ? R.color.p2p_primary : R.color.p2p_icon)));
            button.setBackgroundResource(selected ? R.drawable.bg_option_selected : 0);
        }
        updateBackNavigation();
    }
}
