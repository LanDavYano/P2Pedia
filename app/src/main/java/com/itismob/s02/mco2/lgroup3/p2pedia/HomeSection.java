package com.itismob.s02.mco2.lgroup3.p2pedia;

import android.content.Context;
import android.graphics.drawable.GradientDrawable;
import android.os.Handler;
import android.os.Looper;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.view.inputmethod.EditorInfo;
import android.view.inputmethod.InputMethodManager;
import android.widget.AutoCompleteTextView;
import android.widget.BaseAdapter;
import android.widget.ImageButton;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.widget.ListPopupWindow;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.GridLayoutManager;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.PagerSnapHelper;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.button.MaterialButton;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;

public class HomeSection {

    public interface OnHomeNavigationListener {
        void onOpenRouteDetail(RouteItem routeItem);
        void onOpenTerminalRoutes(String terminalName);
    }

    private final AppCompatActivity activity;
    private final OnHomeNavigationListener navigationListener;

    private final AutoCompleteTextView actvFrom;
    private final AutoCompleteTextView actvTo;
    private ListPopupWindow fromPopup;
    private ListPopupWindow toPopup;

    private final GeocodingHelper geocodingHelper;
    private final RouteSearchHelper routeSearchHelper;
    private final Handler debounceHandler = new Handler(Looper.getMainLooper());
    private final AtomicInteger fromRequestSeq = new AtomicInteger(0);
    private final AtomicInteger toRequestSeq = new AtomicInteger(0);
    private Runnable pendingFromSearch;
    private Runnable pendingToSearch;
    private GeocodedPlace selectedFromPlace;
    private GeocodedPlace selectedToPlace;
    private boolean suppressTextWatcher = false;

    private final LinearLayout sectionAdvisories;
    private final TextView tvAdvisoriesHeader;
    private final LinearLayout layoutAdvisoryDots;
    private final List<AdvisoryItem> allAdvisories;
    private final List<AdvisoryItem> visibleAdvisories;
    private AdvisoryAdapter advisoryAdapter;
    private int currentAdvisoryIndex = 0;

    private final SavedRouteAdapter savedAdapter;
    private final View savedEmptyHint;

    public HomeSection(AppCompatActivity activity, View root, OnHomeNavigationListener listener) {
        this.activity = activity;
        this.navigationListener = listener;
        this.geocodingHelper = new GeocodingHelper();
        this.routeSearchHelper = new RouteSearchHelper(activity, geocodingHelper);

        ImageButton btnNotifications = root.findViewById(R.id.btnHomeNotifications);
        this.actvFrom = root.findViewById(R.id.actvFrom);
        this.actvTo = root.findViewById(R.id.actvTo);
        View btnSwap = root.findViewById(R.id.btnSwapLocations);
        MaterialButton btnSearchRoutes = root.findViewById(R.id.btnSearchRoutes);

        this.sectionAdvisories = root.findViewById(R.id.sectionAdvisories);
        this.tvAdvisoriesHeader = root.findViewById(R.id.tvAdvisoriesHeader);
        RecyclerView rvAdvisories = root.findViewById(R.id.rvHomeAdvisories);
        this.layoutAdvisoryDots = root.findViewById(R.id.layoutAdvisoryDots);

        RecyclerView rvSavedRoutes = root.findViewById(R.id.rvHomeSavedRoutes);
        RecyclerView rvTopTerminals = root.findViewById(R.id.rvHomeTopTerminals);

        setupSearchInputs(btnSwap, btnSearchRoutes);

        this.allAdvisories = getSampleAdvisories();
        this.visibleAdvisories = new ArrayList<>(allAdvisories);
        setupAdvisoriesCarousel(rvAdvisories);
        btnNotifications.setOnClickListener(v -> showAdvisoriesInboxDialog());

        rvSavedRoutes.setLayoutManager(new GridLayoutManager(activity, 2));
        savedEmptyHint = root.findViewById(R.id.tvHomeSavedEmpty);
        savedAdapter = new SavedRouteAdapter(new ArrayList<>(), routeItem -> {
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
        actvFrom.setAdapter(null);
        actvTo.setAdapter(null);

        PlaceSuggestionAdapter fromAdapter = new PlaceSuggestionAdapter(activity);
        PlaceSuggestionAdapter toAdapter = new PlaceSuggestionAdapter(activity);

        List<GeocodedPlace> initialTerminals = routeSearchHelper.getTerminalSuggestions("");
        fromAdapter.setSuggestions(initialTerminals);
        toAdapter.setSuggestions(initialTerminals);

        fromPopup = createSuggestionPopup(actvFrom, fromAdapter);
        toPopup = createSuggestionPopup(actvTo, toAdapter);

        routeSearchHelper.loadTerminalsAsync(terminals -> {
            if (actvFrom.getText().toString().trim().isEmpty()) {
                fromAdapter.setSuggestions(routeSearchHelper.getTerminalSuggestions(""));
            }
            if (actvTo.getText().toString().trim().isEmpty()) {
                toAdapter.setSuggestions(routeSearchHelper.getTerminalSuggestions(""));
            }
        });

        fromPopup.setOnItemClickListener((parent, view, position, id) -> {
            if (pendingFromSearch != null) debounceHandler.removeCallbacks(pendingFromSearch);
            fromRequestSeq.incrementAndGet();

            GeocodedPlace clicked = fromAdapter.getItem(position);
            if (clicked != null) {
                selectedFromPlace = clicked;
                setFieldTextSilently(actvFrom, clicked.getTitle());
            }
            fromPopup.dismiss();
        });

        toPopup.setOnItemClickListener((parent, view, position, id) -> {
            if (pendingToSearch != null) debounceHandler.removeCallbacks(pendingToSearch);
            toRequestSeq.incrementAndGet();

            GeocodedPlace clicked = toAdapter.getItem(position);
            if (clicked != null) {
                selectedToPlace = clicked;
                setFieldTextSilently(actvTo, clicked.getTitle());
            }
            toPopup.dismiss();
        });

        setupFieldPopupTriggers(actvFrom, fromAdapter, fromPopup, toPopup);
        setupFieldPopupTriggers(actvTo, toAdapter, toPopup, fromPopup);

        attachAutocompleteWatcher(actvFrom, fromAdapter, fromPopup, true);
        attachAutocompleteWatcher(actvTo, toAdapter, toPopup, false);

        btnSwap.setOnClickListener(v -> {
            fromPopup.dismiss();
            toPopup.dismiss();

            String fromText = actvFrom.getText().toString();
            String toText = actvTo.getText().toString();
            GeocodedPlace tempPlace = selectedFromPlace;
            selectedFromPlace = selectedToPlace;
            selectedToPlace = tempPlace;

            setFieldTextSilently(actvFrom, toText);
            setFieldTextSilently(actvTo, fromText);
        });

        btnSearchRoutes.setOnClickListener(v -> triggerRouteSearch(btnSearchRoutes));

        actvTo.setOnEditorActionListener((v, actionId, event) -> {
            if (actionId == EditorInfo.IME_ACTION_SEARCH || actionId == EditorInfo.IME_ACTION_DONE) {
                triggerRouteSearch(btnSearchRoutes);
                return true;
            }
            return false;
        });
    }

    private ListPopupWindow createSuggestionPopup(AutoCompleteTextView field, PlaceSuggestionAdapter adapter) {
        ListPopupWindow popup = new ListPopupWindow(activity);
        popup.setAdapter(adapter);
        View anchor = field.getParent() instanceof View ? (View) field.getParent() : field;
        popup.setAnchorView(anchor);
        popup.setModal(false);
        popup.setInputMethodMode(ListPopupWindow.INPUT_METHOD_NEEDED);
        popup.setHeight(ListPopupWindow.WRAP_CONTENT);
        return popup;
    }

    private void setupFieldPopupTriggers(
            AutoCompleteTextView field,
            PlaceSuggestionAdapter adapter,
            ListPopupWindow ownPopup,
            ListPopupWindow otherPopup
    ) {
        Runnable showPopup = () -> {
            if (!field.isAttachedToWindow()) return;
            otherPopup.dismiss();
            String query = field.getText().toString().trim();
            if (query.isEmpty()) {
                adapter.setSuggestions(routeSearchHelper.getTerminalSuggestions(""));
            }
            if (adapter.getCount() > 0 && !ownPopup.isShowing()) {
                ownPopup.show();
            }
        };

        field.setOnFocusChangeListener((v, hasFocus) -> {
            if (hasFocus) {
                field.post(showPopup);
            } else {
                field.postDelayed(() -> {
                    if (!field.hasFocus()) {
                        ownPopup.dismiss();
                    }
                }, 150);
            }
        });

        field.setOnClickListener(v -> field.post(showPopup));
    }

    private void attachAutocompleteWatcher(
            AutoCompleteTextView field,
            PlaceSuggestionAdapter adapter,
            ListPopupWindow popup,
            boolean isOrigin
    ) {
        field.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {}

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {}

            @Override
            public void afterTextChanged(Editable s) {
                if (suppressTextWatcher) return;

                if (isOrigin) {
                    selectedFromPlace = null;
                    if (pendingFromSearch != null) debounceHandler.removeCallbacks(pendingFromSearch);
                } else {
                    selectedToPlace = null;
                    if (pendingToSearch != null) debounceHandler.removeCallbacks(pendingToSearch);
                }

                String query = s.toString().trim();
                List<GeocodedPlace> terminalMatches = routeSearchHelper.getTerminalSuggestions(query);
                adapter.setSuggestions(terminalMatches);

                if (field.hasFocus()) {
                    if (!terminalMatches.isEmpty()) {
                        if (!popup.isShowing()) popup.show();
                    } else if (query.length() < 2) {
                        popup.dismiss();
                    }
                }

                if (query.length() < 2) {
                    return;
                }

                int seq = isOrigin ? fromRequestSeq.incrementAndGet() : toRequestSeq.incrementAndGet();
                Runnable task = () -> geocodingHelper.searchPlacesAsync(query, new GeocodingHelper.GeocodeCallback() {
                    @Override
                    public void onResults(List<GeocodedPlace> places) {
                        int latestSeq = isOrigin ? fromRequestSeq.get() : toRequestSeq.get();
                        if (seq != latestSeq) return;

                        if (places.isEmpty() && query.length() == 2 && !terminalMatches.isEmpty()) {
                            String fallbackQuery = terminalMatches.get(0).getTitle();
                            geocodingHelper.searchPlacesAsync(fallbackQuery, new GeocodingHelper.GeocodeCallback() {
                                @Override
                                public void onResults(List<GeocodedPlace> fallbackPlaces) {
                                    int currentSeq = isOrigin ? fromRequestSeq.get() : toRequestSeq.get();
                                    if (seq != currentSeq) return;
                                    applyCombinedSuggestions(field, adapter, popup, terminalMatches, fallbackPlaces);
                                }

                                @Override
                                public void onError(String message) {}
                            });
                            return;
                        }

                        applyCombinedSuggestions(field, adapter, popup, terminalMatches, places);
                    }

                    @Override
                    public void onError(String message) {
                        // Keep local DirectoryDatabase terminal matches visible if offline
                    }
                });

                if (isOrigin) {
                    pendingFromSearch = task;
                } else {
                    pendingToSearch = task;
                }
                debounceHandler.postDelayed(task, 350);
            }
        });
    }

    private static void applyCombinedSuggestions(
            AutoCompleteTextView field,
            PlaceSuggestionAdapter adapter,
            ListPopupWindow popup,
            List<GeocodedPlace> terminalMatches,
            List<GeocodedPlace> places
    ) {
        List<GeocodedPlace> combined = new ArrayList<>(terminalMatches);
        for (GeocodedPlace place : places) {
            if (!containsTitle(combined, place.getTitle())) {
                combined.add(place);
            }
        }
        adapter.setSuggestions(combined);
        if (field.hasFocus()) {
            if (!combined.isEmpty()) {
                if (!popup.isShowing()) popup.show();
            } else {
                popup.dismiss();
            }
        }
    }

    private static boolean containsTitle(List<GeocodedPlace> list, String title) {
        for (GeocodedPlace item : list) {
            if (item.getTitle().equalsIgnoreCase(title)) {
                return true;
            }
        }
        return false;
    }

    private void setFieldTextSilently(AutoCompleteTextView field, String text) {
        suppressTextWatcher = true;
        field.setText(text);
        field.setSelection(text.length());
        suppressTextWatcher = false;
    }

    private void triggerRouteSearch(MaterialButton btnSearchRoutes) {
        if (fromPopup != null) fromPopup.dismiss();
        if (toPopup != null) toPopup.dismiss();
        hideKeyboard();

        String from = actvFrom.getText().toString().trim();
        String to = actvTo.getText().toString().trim();

        if (from.isEmpty() && to.isEmpty()) {
            Toast.makeText(activity, "Please select a From or To location.", Toast.LENGTH_SHORT).show();
            return;
        }

        btnSearchRoutes.setEnabled(false);
        routeSearchHelper.resolveSearchAsync(
                from,
                selectedFromPlace,
                to,
                selectedToPlace,
                new RouteSearchHelper.RouteMatchCallback() {
                    @Override
                    public void onRouteMatched(RouteItem routeItem, String statusBanner) {
                        btnSearchRoutes.setEnabled(true);
                        if (statusBanner != null && !statusBanner.isEmpty()) {
                            Toast.makeText(activity, statusBanner, Toast.LENGTH_LONG).show();
                        }
                        if (navigationListener != null) {
                            navigationListener.onOpenRouteDetail(routeItem);
                        }
                    }

                    @Override
                    public void onTerminalMatched(String terminalName, String statusBanner) {
                        btnSearchRoutes.setEnabled(true);
                        if (statusBanner != null && !statusBanner.isEmpty()) {
                            Toast.makeText(activity, statusBanner, Toast.LENGTH_LONG).show();
                        }
                        if (navigationListener != null) {
                            navigationListener.onOpenTerminalRoutes(terminalName);
                        }
                    }

                    @Override
                    public void onNoMatch(String message) {
                        btnSearchRoutes.setEnabled(true);
                        Toast.makeText(activity, message, Toast.LENGTH_SHORT).show();
                    }
                }
        );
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

    private void setupAdvisoriesCarousel(RecyclerView rvAdvisories) {
        LinearLayoutManager layoutManager = new LinearLayoutManager(
                activity,
                LinearLayoutManager.HORIZONTAL,
                false
        );
        rvAdvisories.setLayoutManager(layoutManager);

        PagerSnapHelper snapHelper = new PagerSnapHelper();
        snapHelper.attachToRecyclerView(rvAdvisories);

        advisoryAdapter = new AdvisoryAdapter(visibleAdvisories, new AdvisoryAdapter.OnAdvisoryActionListener() {
            @Override
            public void onAdvisoryClick(AdvisoryItem item) {
                new MaterialAlertDialogBuilder(activity)
                        .setTitle(item.getSource())
                        .setMessage(item.getTimestamp() + "\n\n" + item.getTitle() + "\n\n" + item.getDetails())
                        .setPositiveButton("Close", null)
                        .show();
            }

            @Override
            public void onDismissAdvisory(int position) {
                visibleAdvisories.remove(position);
                advisoryAdapter.notifyItemRemoved(position);

                if (visibleAdvisories.isEmpty()) {
                    sectionAdvisories.setVisibility(View.GONE);
                } else {
                    if (currentAdvisoryIndex >= visibleAdvisories.size()) {
                        currentAdvisoryIndex = visibleAdvisories.size() - 1;
                    }
                    refreshAdvisoriesHeaderAndDots();
                }
            }
        });
        rvAdvisories.setAdapter(advisoryAdapter);

        rvAdvisories.addOnScrollListener(new RecyclerView.OnScrollListener() {
            @Override
            public void onScrollStateChanged(@NonNull RecyclerView recyclerView, int newState) {
                if (newState == RecyclerView.SCROLL_STATE_IDLE) {
                    View snappedView = snapHelper.findSnapView(layoutManager);
                    if (snappedView != null) {
                        int pos = layoutManager.getPosition(snappedView);
                        if (pos != RecyclerView.NO_POSITION && pos != currentAdvisoryIndex) {
                            currentAdvisoryIndex = pos;
                            updateDotsIndicator(currentAdvisoryIndex);
                        }
                    }
                }
            }
        });

        refreshAdvisoriesHeaderAndDots();
    }

    private void refreshAdvisoriesHeaderAndDots() {
        tvAdvisoriesHeader.setText(activity.getString(R.string.home_advisories_header, visibleAdvisories.size()));
        updateDotsIndicator(currentAdvisoryIndex);
    }

    private void updateDotsIndicator(int activeIndex) {
        layoutAdvisoryDots.removeAllViews();
        int count = visibleAdvisories.size();
        if (count <= 1) {
            layoutAdvisoryDots.setVisibility(View.GONE);
            return;
        }
        layoutAdvisoryDots.setVisibility(View.VISIBLE);

        int activeWidth = dpToPx(18);
        int dotSize = dpToPx(6);
        int margin = dpToPx(3);
        int activeColor = ContextCompat.getColor(activity, R.color.p2p_primary);
        int inactiveColor = ContextCompat.getColor(activity, R.color.p2p_border);

        for (int i = 0; i < count; i++) {
            View dot = new View(activity);
            LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(
                    i == activeIndex ? activeWidth : dotSize,
                    dotSize
            );
            params.setMargins(margin, 0, margin, 0);
            dot.setLayoutParams(params);

            GradientDrawable shape = new GradientDrawable();
            shape.setShape(GradientDrawable.RECTANGLE);
            shape.setCornerRadius(dotSize / 2f);
            shape.setColor(i == activeIndex ? activeColor : inactiveColor);
            dot.setBackground(shape);

            layoutAdvisoryDots.addView(dot);
        }
    }

    private void showAdvisoriesInboxDialog() {
        StringBuilder message = new StringBuilder();
        for (int i = 0; i < allAdvisories.size(); i++) {
            AdvisoryItem item = allAdvisories.get(i);
            message.append("• ").append(item.getSource())
                    .append(" (").append(item.getTimestamp()).append(")\n")
                    .append(item.getDetails());
            if (i < allAdvisories.size() - 1) {
                message.append("\n\n");
            }
        }

        MaterialAlertDialogBuilder builder = new MaterialAlertDialogBuilder(activity)
                .setTitle("Service Advisories (" + allAdvisories.size() + ")")
                .setMessage(message.toString())
                .setPositiveButton("Close", null);

        if (visibleAdvisories.size() < allAdvisories.size()) {
            builder.setNeutralButton("Restore Banners", (dialog, which) -> {
                int oldSize = visibleAdvisories.size();
                visibleAdvisories.clear();
                if (oldSize > 0) {
                    advisoryAdapter.notifyItemRangeRemoved(0, oldSize);
                }
                visibleAdvisories.addAll(allAdvisories);
                advisoryAdapter.notifyItemRangeInserted(0, visibleAdvisories.size());
                currentAdvisoryIndex = 0;
                sectionAdvisories.setVisibility(View.VISIBLE);
                refreshAdvisoriesHeaderAndDots();
            });
        }

        builder.show();
    }

    private int dpToPx(int dp) {
        return Math.round(dp * activity.getResources().getDisplayMetrics().density);
    }

    public void updateSavedRoutes(List<RouteItem> routes) {
        savedAdapter.updateData(new ArrayList<>(routes.subList(0, Math.min(3, routes.size()))));
        savedEmptyHint.setVisibility(routes.isEmpty() ? View.VISIBLE : View.GONE);
    }

    private List<AdvisoryItem> getSampleAdvisories() {
        List<AdvisoryItem> list = new ArrayList<>();
        list.add(new AdvisoryItem(
                "DOTr / LTFRB Advisory",
                "Nov 21, 2026 at 08:00",
                "[Advisories] Regular Weekday P2P Schedules Active Today",
                "All P2P bus operations follow regular schedules today. Please arrive 10 minutes before departure."
        ));
        list.add(new AdvisoryItem(
                "One Ayala & PITX Terminal",
                "Nov 21, 2026 at 07:30",
                "[Payment] Beep Card & Cash Accepted at Boarding Bays",
                "Ensure your Beep Card has sufficient balance prior to queuing at One Ayala and PITX loading bays."
        ));
        list.add(new AdvisoryItem(
                "MMDA Traffic Bulletin",
                "Nov 21, 2026 at 06:45",
                "[Traffic] Moderate Build-Up Along EDSA Southbound",
                "Expect an additional 10–15 minutes travel time for Ayala and Alabang bound trips during peak hours."
        ));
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

    private static final class PlaceSuggestionAdapter extends BaseAdapter {
        private final LayoutInflater inflater;
        private final List<GeocodedPlace> items = new ArrayList<>();

        PlaceSuggestionAdapter(@NonNull Context context) {
            this.inflater = LayoutInflater.from(context);
        }

        void setSuggestions(List<GeocodedPlace> newItems) {
            items.clear();
            if (newItems != null) {
                items.addAll(newItems);
            }
            notifyDataSetChanged();
        }

        @Override
        public int getCount() {
            return items.size();
        }

        @Nullable
        @Override
        public GeocodedPlace getItem(int position) {
            if (position < 0 || position >= items.size()) {
                return null;
            }
            return items.get(position);
        }

        @Override
        public long getItemId(int position) {
            return position;
        }

        @NonNull
        @Override
        public View getView(int position, @Nullable View convertView, @NonNull ViewGroup parent) {
            View row = convertView != null
                    ? convertView
                    : inflater.inflate(android.R.layout.simple_list_item_2, parent, false);

            GeocodedPlace place = getItem(position);
            if (place != null) {
                TextView line1 = row.findViewById(android.R.id.text1);
                TextView line2 = row.findViewById(android.R.id.text2);
                line1.setText(place.isTerminal() ? "🚌 " + place.getTitle() : "📍 " + place.getTitle());
                line2.setText(place.getSubtitle());
            }
            return row;
        }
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