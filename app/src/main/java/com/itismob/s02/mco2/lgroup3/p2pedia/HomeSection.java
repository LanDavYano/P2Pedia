package com.itismob.s02.mco2.lgroup3.p2pedia;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.view.inputmethod.EditorInfo;
import android.widget.ArrayAdapter;
import android.widget.AutoCompleteTextView;
import android.widget.ImageButton;
import android.widget.TextView;
import android.widget.Toast;

import android.content.Context;
import android.view.inputmethod.InputMethodManager;
import com.google.android.material.button.MaterialButton;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.GridLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.card.MaterialCardView;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;

import java.util.ArrayList;
import java.util.List;

public class HomeSection {

    public interface OnHomeNavigationListener {
        void onOpenRouteDetail(RouteItem routeItem);
        void onOpenTerminalRoutes(String terminalName);
    }

    private final AppCompatActivity activity;
    private final OnHomeNavigationListener navigationListener;

    private final AutoCompleteTextView actvFrom;
    private final AutoCompleteTextView actvTo;
    private final MaterialCardView cardAnnouncement;

    public HomeSection(AppCompatActivity activity, View root, OnHomeNavigationListener listener) {
        this.activity = activity;
        this.navigationListener = listener;

        ImageButton btnNotifications = root.findViewById(R.id.btnHomeNotifications);
        this.actvFrom = root.findViewById(R.id.actvFrom);
        this.actvTo = root.findViewById(R.id.actvTo);
        View btnSwap = root.findViewById(R.id.btnSwapLocations);
        MaterialButton btnSearchRoutes = root.findViewById(R.id.btnSearchRoutes);
        this.cardAnnouncement = root.findViewById(R.id.cardAnnouncement);
        ImageButton btnCloseAnnouncement = root.findViewById(R.id.btnCloseAnnouncement);
        RecyclerView rvSavedRoutes = root.findViewById(R.id.rvHomeSavedRoutes);
        RecyclerView rvTopTerminals = root.findViewById(R.id.rvHomeTopTerminals);

        setupSearchInputs(btnSwap, btnSearchRoutes);

        btnCloseAnnouncement.setOnClickListener(v -> cardAnnouncement.setVisibility(View.GONE));
        btnNotifications.setOnClickListener(v -> showNotificationsDialog());

        rvSavedRoutes.setLayoutManager(new GridLayoutManager(activity, 2));
        SavedRouteAdapter savedAdapter = new SavedRouteAdapter(getSampleSavedRoutes(), routeItem -> {
            if (navigationListener != null) {
                navigationListener.onOpenRouteDetail(routeItem);
            }
        });
        rvSavedRoutes.setAdapter(savedAdapter);

        rvTopTerminals.setLayoutManager(new GridLayoutManager(activity, 2));
        TopTerminalAdapter terminalAdapter = new TopTerminalAdapter(getSampleTopTerminals(), item -> {
            if (navigationListener != null) {
                navigationListener.onOpenTerminalRoutes(item.getTitle());
            }
        });
        rvTopTerminals.setAdapter(terminalAdapter);
    }

    private void setupSearchInputs(View btnSwap, MaterialButton btnSearchRoutes) {
        String[] locations = {
                "Alabang Town Center",
                "Araneta City Bus Port (Cubao)",
                "BGC (Market Market)",
                "Clark Airport",
                "Greenbelt 1",
                "One Ayala",
                "Parañaque Integrated Terminal Exchange (PITX)",
                "Santa Rosa (Nuvali)",
                "SM North EDSA Bus Terminal",
                "TriNoma"
        };

        ArrayAdapter<String> locationAdapter = new ArrayAdapter<>(
                activity,
                android.R.layout.simple_dropdown_item_1line,
                locations
        );
        actvFrom.setAdapter(locationAdapter);
        actvTo.setAdapter(locationAdapter);

        // Show options immediately when tapped
        actvFrom.setOnClickListener(v -> actvFrom.showDropDown());
        actvTo.setOnClickListener(v -> actvTo.showDropDown());

        btnSwap.setOnClickListener(v -> {
            String fromText = actvFrom.getText().toString();
            String toText = actvTo.getText().toString();
            actvFrom.setText(toText, false);
            actvTo.setText(fromText, false);
        });

        btnSearchRoutes.setOnClickListener(v -> triggerRouteSearch());

        actvTo.setOnEditorActionListener((v, actionId, event) -> {
            if (actionId == EditorInfo.IME_ACTION_SEARCH || actionId == EditorInfo.IME_ACTION_DONE) {
                triggerRouteSearch();
                return true;
            }
            return false;
        });
    }

    private void triggerRouteSearch() {
        hideKeyboard();

        String from = actvFrom.getText().toString().trim();
        String to = actvTo.getText().toString().trim();

        if (from.isEmpty() && to.isEmpty()) {
            Toast.makeText(activity, "Please select a From or To location.", Toast.LENGTH_SHORT).show();
            return;
        }

        if (!from.isEmpty() && !to.isEmpty()) {
            RouteItem searchedRoute = new RouteItem(
                    from + " to " + to,
                    "₱110",
                    "ETA: 35-45 mins",
                    "Next: 6:00 pm"
            );
            if (navigationListener != null) {
                navigationListener.onOpenRouteDetail(searchedRoute);
            }
        } else {
            String terminalQuery = !from.isEmpty() ? from : to;
            if (navigationListener != null) {
                navigationListener.onOpenTerminalRoutes(terminalQuery);
            }
        }
    }

    private void hideKeyboard() {
        View focused = activity.getCurrentFocus();
        if (focused != null) {
            InputMethodManager imm = (InputMethodManager) activity.getSystemService(Context.INPUT_METHOD_SERVICE);
            if (imm != null) {
                imm.hideSoftInputFromWindow(focused.getWindowToken(), 0);
            }
            focused.clearFocus();
        }
    }

    private void showNotificationsDialog() {
        new MaterialAlertDialogBuilder(activity)
                .setTitle("Service Advisories")
                .setMessage("• DOTr / LTFRB: Regular weekday P2P schedules are active today.\n\n• One Ayala & PITX: Beep Card or cash accepted at boarding bays.")
                .setPositiveButton("Close", null)
                .setNeutralButton("Show Banner", (dialog, which) ->
                        cardAnnouncement.setVisibility(View.VISIBLE))
                .show();
    }

    private List<RouteItem> getSampleSavedRoutes() {
        List<RouteItem> list = new ArrayList<>();
        list.add(new RouteItem("Alabang to Greenbelt", "₱110", "ETA: 30-40 mins", "Next: 5:45 pm"));
        list.add(new RouteItem("PITX to One Ayala", "₱90", "ETA: 25-35 mins", "Next: 6:00 pm"));
        list.add(new RouteItem("TriNoma to Clark Airport", "₱250", "ETA: 90-110 mins", "Next: 6:15 pm"));
        return list;
    }

    private List<CardItem> getSampleTopTerminals() {
        List<CardItem> list = new ArrayList<>();
        list.add(new CardItem("PITX"));
        list.add(new CardItem("One Ayala"));
        list.add(new CardItem("TriNoma"));
        list.add(new CardItem("Araneta City"));
        return list;
    }

    private static class TopTerminalAdapter extends RecyclerView.Adapter<TopTerminalAdapter.ViewHolder> {
        private final List<CardItem> items;
        private final CardAdapter.OnCardClickListener listener;

        TopTerminalAdapter(List<CardItem> items, CardAdapter.OnCardClickListener listener) {
            this.items = items;
            this.listener = listener;
        }

        @NonNull
        @Override
        public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
            View view = LayoutInflater.from(parent.getContext())
                    .inflate(R.layout.item_top_terminal_card, parent, false);
            return new ViewHolder(view);
        }

        @Override
        public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
            CardItem item = items.get(position);
            holder.tvTitle.setText(item.getTitle());
            holder.itemView.setOnClickListener(v -> {
                if (listener != null) {
                    listener.onCardClick(item);
                }
            });
        }

        @Override
        public int getItemCount() {
            return items.size();
        }

        static class ViewHolder extends RecyclerView.ViewHolder {
            TextView tvTitle;

            ViewHolder(@NonNull View itemView) {
                super(itemView);
                tvTitle = itemView.findViewById(R.id.tvCardTitle);
            }
        }
    }
}