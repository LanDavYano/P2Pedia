package com.itismob.s02.mco2.lgroup3.p2pedia;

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
import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Binds the selected-route layout using sample values only. */
public class SelectedRouteSection {
    private final View root;
    private final RoutePreviewState preview;
    private final Runnable onSavedChanged;
    private final TabLayout tabs;
    private final MaterialButtonToggleGroup days;
    private final MaterialButtonToggleGroup direction;
    private RouteItem route;

    public SelectedRouteSection(View root, RoutePreviewState preview, Runnable onBack,
                                Runnable onSavedChanged) {
        this.root = root;
        this.preview = preview;
        this.onSavedChanged = onSavedChanged;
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
            preview.toggle(route);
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
        NestedScrollView scroll = root.findViewById(R.id.routeDetailScroll);
        scroll.post(() -> scroll.scrollTo(0, state == null ? 0 : state.getInt("scroll")));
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
