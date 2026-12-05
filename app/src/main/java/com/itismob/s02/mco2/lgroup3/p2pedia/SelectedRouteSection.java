package com.itismob.s02.mco2.lgroup3.p2pedia;

import android.content.Context;
import android.graphics.Color;
import android.os.Bundle;

import android.view.View;
import android.view.Gravity;
import android.widget.LinearLayout;
import android.widget.TextView;
import androidx.core.content.ContextCompat;
import androidx.core.content.res.ResourcesCompat;
import androidx.core.widget.NestedScrollView;

import com.google.android.material.button.MaterialButton;
import com.google.android.material.button.MaterialButtonToggleGroup;
import com.google.android.material.snackbar.Snackbar;
import com.google.android.material.tabs.TabLayout;

import org.osmdroid.config.Configuration;
import org.osmdroid.tileprovider.tilesource.TileSourceFactory;
import org.osmdroid.util.BoundingBox;
import org.osmdroid.util.GeoPoint;
import org.osmdroid.views.MapView;
import org.osmdroid.views.overlay.Marker;
import org.osmdroid.views.overlay.Polyline;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Binds the selected-route layout using OSRM map rendering and route details. */
public class SelectedRouteSection {
    private static final Map<String, double[]> KNOWN_LOCATIONS = new HashMap<>();
    static {
        KNOWN_LOCATIONS.put("pitx", new double[]{14.5105, 120.9912});
        KNOWN_LOCATIONS.put("parañaque", new double[]{14.5105, 120.9912});
        KNOWN_LOCATIONS.put("one ayala", new double[]{14.5504, 121.0282});
        KNOWN_LOCATIONS.put("ayala", new double[]{14.5504, 121.0282});
        KNOWN_LOCATIONS.put("trinoma", new double[]{14.6531, 121.0333});
        KNOWN_LOCATIONS.put("araneta city", new double[]{14.6207, 121.0535});
        KNOWN_LOCATIONS.put("cubao", new double[]{14.6207, 121.0535});
        KNOWN_LOCATIONS.put("sm north edsa", new double[]{14.6565, 121.0305});
        KNOWN_LOCATIONS.put("valenzuela gateway", new double[]{14.7006, 120.9936});
        KNOWN_LOCATIONS.put("alabang", new double[]{14.4170, 121.0402});
        KNOWN_LOCATIONS.put("bgc", new double[]{14.5508, 121.0537});
        KNOWN_LOCATIONS.put("lawton", new double[]{14.5937, 120.9788});
        KNOWN_LOCATIONS.put("greenbelt", new double[]{14.5526, 121.0205});
        KNOWN_LOCATIONS.put("clark", new double[]{15.1858, 120.5597});
        KNOWN_LOCATIONS.put("sm fairview", new double[]{14.7351, 121.0583});
        KNOWN_LOCATIONS.put("sm megamall", new double[]{14.5843, 121.0568});
        KNOWN_LOCATIONS.put("santa rosa", new double[]{14.2403, 121.0664});
        KNOWN_LOCATIONS.put("biñan", new double[]{14.3382, 121.0827});
        KNOWN_LOCATIONS.put("pacita", new double[]{14.3541, 121.0587});
        KNOWN_LOCATIONS.put("naia", new double[]{14.5186, 121.0123});
        KNOWN_LOCATIONS.put("robinsons galleria", new double[]{14.5888, 121.0592});
        KNOWN_LOCATIONS.put("pasay", new double[]{14.5378, 121.0014});
        KNOWN_LOCATIONS.put("resorts world", new double[]{14.5207, 121.0194});
        KNOWN_LOCATIONS.put("malolos", new double[]{14.8527, 120.8160});
        KNOWN_LOCATIONS.put("balagtas", new double[]{14.8142, 120.9064});
        KNOWN_LOCATIONS.put("pandi", new double[]{14.8690, 120.9708});
        KNOWN_LOCATIONS.put("santa maria", new double[]{14.8189, 120.9592});
        KNOWN_LOCATIONS.put("cainta", new double[]{14.5723, 121.1189});
    }

    private final View root;
    private final RoutePreviewState preview;
    private final Runnable onSavedChanged;
    private final TabLayout tabs;
    private final MaterialButtonToggleGroup days;
    private final MaterialButtonToggleGroup direction;
    private final MapView mapView;
    private final OsrmRouteHelper osrmRouteHelper;
    private RouteItem route;

    public SelectedRouteSection(View root, RoutePreviewState preview, Runnable onBack,
                                Runnable onSavedChanged) {
        this.root = root;
        this.preview = preview;
        this.onSavedChanged = onSavedChanged;
        this.osrmRouteHelper = new OsrmRouteHelper();

        Context context = root.getContext();
        Configuration.getInstance().setUserAgentValue(context.getPackageName());
        Configuration.getInstance().load(context, context.getSharedPreferences("osmdroid", Context.MODE_PRIVATE));

        mapView = root.findViewById(R.id.mapViewRoute);
        if (mapView != null) {
            mapView.setTileSource(TileSourceFactory.MAPNIK);
            mapView.setMultiTouchControls(true);
        }

        root.findViewById(R.id.btnBackToRouteListMap).setOnClickListener(v -> onBack.run());
        tabs = root.findViewById(R.id.routeDetailTabs);
        days = root.findViewById(R.id.routeDayToggle);
        direction = root.findViewById(R.id.routeDirectionToggle);
        tabs.addOnTabSelectedListener(new TabLayout.OnTabSelectedListener() {
            @Override public void onTabSelected(TabLayout.Tab tab) { showPanel(tab.getPosition()); }
            @Override public void onTabUnselected(TabLayout.Tab tab) { }
            @Override public void onTabReselected(TabLayout.Tab tab) { }
        });
        days.addOnButtonCheckedListener((group, id, checked) -> { if (checked) bindSchedule(); });
        direction.addOnButtonCheckedListener((group, id, checked) -> { if (checked) bindSchedule(); });
        root.findViewById(R.id.btnSaveSelectedRoute).setOnClickListener(v -> {
            if (route == null) return;
            preview.toggle(route, root.getContext());
            refreshSaveButton();
            onSavedChanged.run();
            Snackbar.make(root, preview.isSaved(route) ? R.string.route_saved_feedback
                    : R.string.route_removed_feedback, Snackbar.LENGTH_SHORT)
                    .setAnchorView(R.id.btnSaveSelectedRoute).show();
        });
    }

    public void bind(RouteItem item, Bundle state) {
        route = item;
        String[] endpoints = endpoints();
        setText(R.id.tvMapRouteTitle, item.getRouteName().replace(" to ", " → "));
        setText(R.id.tvRouteOrigin, endpoints[0]);
        setText(R.id.tvRouteDestination, endpoints[1]);
        setText(R.id.tvRouteOperator, item.getOperator());
        setText(R.id.tvSelectedEta, item.getEta());
        setText(R.id.tvSelectedNextTrip, item.getNextTrip());
        bindFares();
        days.check(state != null && state.getBoolean("weekend") ? R.id.btnRouteWeekends : R.id.btnRouteWeekdays);
        direction.check(state != null && state.getBoolean("return") ? R.id.btnRouteReturn : R.id.btnRouteOutbound);
        int panel = state == null ? 0 : state.getInt("panel");
        tabs.selectTab(tabs.getTabAt(panel));
        showPanel(panel);
        bindSchedule();
        refreshSaveButton();
        bindMapRoute(endpoints);
        NestedScrollView scroll = root.findViewById(R.id.routeDetailScroll);
        scroll.post(() -> scroll.scrollTo(0, state == null ? 0 : state.getInt("scroll")));
    }

    private void bindMapRoute(String[] endpoints) {
        if (mapView == null) return;
        mapView.getOverlays().clear();

        double[] startCoords = resolveCoordinates(endpoints[0], 14.5105, 120.9912); // Default: PITX
        double[] endCoords = resolveCoordinates(endpoints[1], 14.5504, 121.0282);   // Default: One Ayala

        osrmRouteHelper.fetchRouteAsync(startCoords[0], startCoords[1], endCoords[0], endCoords[1],
                new OsrmRouteHelper.RouteCallback() {
                    @Override
                    public void onRouteFetched(List<GeoPoint> geoPoints, double distanceMeters, double durationSeconds) {
                        if (geoPoints == null || geoPoints.isEmpty()) {
                            renderFallbackMarkers(endpoints, startCoords, endCoords);
                            return;
                        }

                        Polyline line = new Polyline();
                        line.setPoints(geoPoints);
                        line.getOutlinePaint().setColor(Color.parseColor("#1B6B93"));
                        line.getOutlinePaint().setStrokeWidth(12f);

                        Marker startMarker = new Marker(mapView);
                        startMarker.setPosition(geoPoints.get(0));
                        startMarker.setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_BOTTOM);
                        startMarker.setTitle("Origin: " + endpoints[0]);

                        Marker endMarker = new Marker(mapView);
                        endMarker.setPosition(geoPoints.get(geoPoints.size() - 1));
                        endMarker.setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_BOTTOM);
                        endMarker.setTitle("Destination: " + endpoints[1]);

                        mapView.getOverlays().add(line);
                        mapView.getOverlays().add(startMarker);
                        mapView.getOverlays().add(endMarker);

                        BoundingBox box = BoundingBox.fromGeoPoints(geoPoints);
                        mapView.post(() -> {
                            mapView.zoomToBoundingBox(box, true, 80);
                            mapView.invalidate();
                        });
                    }

                    @Override
                    public void onError(String message) {
                        renderFallbackMarkers(endpoints, startCoords, endCoords);
                    }
                });
    }

    private void renderFallbackMarkers(String[] endpoints, double[] startCoords, double[] endCoords) {
        GeoPoint startPt = new GeoPoint(startCoords[0], startCoords[1]);
        GeoPoint endPt = new GeoPoint(endCoords[0], endCoords[1]);

        Marker startMarker = new Marker(mapView);
        startMarker.setPosition(startPt);
        startMarker.setTitle("Origin: " + endpoints[0]);

        Marker endMarker = new Marker(mapView);
        endMarker.setPosition(endPt);
        endMarker.setTitle("Destination: " + endpoints[1]);

        mapView.getOverlays().add(startMarker);
        mapView.getOverlays().add(endMarker);

        List<GeoPoint> points = new ArrayList<>();
        points.add(startPt);
        points.add(endPt);

        mapView.post(() -> {
            mapView.zoomToBoundingBox(BoundingBox.fromGeoPoints(points), true, 80);
            mapView.invalidate();
        });
    }

    private static double[] resolveCoordinates(String name, double defaultLat, double defaultLon) {
        if (name == null) return new double[]{defaultLat, defaultLon};
        String lower = name.toLowerCase(Locale.ROOT);
        for (Map.Entry<String, double[]> entry : KNOWN_LOCATIONS.entrySet()) {
            if (lower.contains(entry.getKey())) {
                return entry.getValue();
            }
        }
        return new double[]{defaultLat, defaultLon};
    }

    public Bundle saveState() {
        Bundle state = new Bundle();
        state.putBundle("route", RoutePreviewState.writeRoute(route));
        state.putInt("panel", tabs.getSelectedTabPosition());
        state.putBoolean("weekend", days.getCheckedButtonId() == R.id.btnRouteWeekends);
        state.putBoolean("return", direction.getCheckedButtonId() == R.id.btnRouteReturn);
        state.putInt("scroll", root.findViewById(R.id.routeDetailScroll).getScrollY());
        return state;
    }

    private String[] endpoints() {
        String[] parts = route.getRouteName().split(" to ", 2);
        return parts.length == 2 ? parts : new String[]{route.getRouteName(),
                root.getContext().getString(R.string.route_fare_unknown)};
    }

    private void showPanel(int index) {
        root.findViewById(R.id.routeSchedulePanel).setVisibility(index == 0 ? View.VISIBLE : View.GONE);
        root.findViewById(R.id.routeFarePanel).setVisibility(index == 1 ? View.VISIBLE : View.GONE);
        root.findViewById(R.id.routePaymentPanel).setVisibility(index == 2 ? View.VISIBLE : View.GONE);
    }

    private void refreshSaveButton() {
        MaterialButton button = root.findViewById(R.id.btnSaveSelectedRoute);
        button.setText(preview.isSaved(route) ? R.string.route_saved : R.string.route_save);
        button.setIconResource(preview.isSaved(route) ? R.drawable.ic_check : R.drawable.ic_bookmark);
    }

    private void bindFares() {
        // Accept both legacy route-list prices and the compact Home-card prices.
        Matcher numbers = Pattern.compile("[0-9]+(?:\\.[0-9]+)?").matcher(route.getRouteCost());
        String regular = root.getContext().getString(R.string.route_fare_unknown);
        String discounted = regular;
        if (numbers.find()) {
            double fare = Double.parseDouble(numbers.group());
            regular = money(fare);
            discounted = money(numbers.find() ? Double.parseDouble(numbers.group()) : fare * .8);
        }
        setText(R.id.tvRegularFare, regular);
        setText(R.id.tvStudentFare, discounted);
        setText(R.id.tvSeniorFare, discounted);
        setText(R.id.tvPwdFare, discounted);
    }

    private String money(double value) {
        return String.format(Locale.getDefault(), value == Math.rint(value) ? "₱%,.0f" : "₱%,.2f", value);
    }

    private void bindSchedule() {
        if (route == null) return;
        boolean weekend = days.getCheckedButtonId() == R.id.btnRouteWeekends;
        boolean returning = direction.getCheckedButtonId() == R.id.btnRouteReturn;
        String[] endpoints = endpoints();
        setText(R.id.tvScheduleDirection, root.getContext().getString(R.string.route_direction,
                endpoints[returning ? 1 : 0], endpoints[returning ? 0 : 1]));
        setText(R.id.tvScheduleHours, root.getContext().getString(weekend
                ? R.string.route_weekend_hours : R.string.route_weekday_hours));
        LinearLayout rows = root.findViewById(R.id.routeScheduleRows);
        rows.removeAllViews();
        Matcher duration = Pattern.compile("[0-9]+").matcher(route.getEta());
        int minutes = duration.find() ? Integer.parseInt(duration.group()) : 40;
        int first = (weekend ? 420 : 330) + (returning ? 30 : 0);
        for (int i = 0; i < 6; i++) {
            LinearLayout row = new LinearLayout(root.getContext());
            row.setOrientation(LinearLayout.HORIZONTAL);
            row.setBackgroundColor(ContextCompat.getColor(root.getContext(), i % 2 == 0
                    ? R.color.p2p_surface_muted : R.color.p2p_background));
            int departure = first + i * (weekend ? 60 : 30);
            row.addView(timeCell(departure, false));
            row.addView(timeCell(departure + minutes, true));
            rows.addView(row);
        }
    }

    private TextView timeCell(int minutes, boolean arrival) {
        TextView cell = new TextView(root.getContext());
        cell.setLayoutParams(new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1));
        int hour = (minutes / 60) % 24;
        cell.setText(String.format(Locale.getDefault(), "%d:%02d %s", hour % 12 == 0 ? 12 : hour % 12,
                minutes % 60, hour < 12 ? "am" : "pm"));
        cell.setTextSize(14);
        cell.setGravity(arrival ? Gravity.END : Gravity.START);
        cell.setTextColor(ContextCompat.getColor(root.getContext(), R.color.p2p_text_primary));
        cell.setTypeface(ResourcesCompat.getFont(root.getContext(), R.font.plus_jakarta_sans_regular));
        int padding = Math.round(12 * root.getResources().getDisplayMetrics().density);
        cell.setPadding(padding, padding, padding, padding);
        return cell;
    }

    private void setText(int id, String value) { ((TextView) root.findViewById(id)).setText(value); }
}