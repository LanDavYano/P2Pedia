package com.itismob.s02.mco2.lgroup3.p2pedia;

import android.os.Bundle;
import java.util.ArrayList;
import java.util.List;

/** UI-only fixtures and bookmark state. No database, network, or account persistence. */
public class RoutePreviewState {
    private final List<RouteItem> saved = new ArrayList<>();

    public RoutePreviewState(Bundle state) {
        if (state == null) {
            saved.add(new RouteItem("Alabang to Greenbelt", "₱110", "ETA: 30-40 mins", "Next: 5:45 pm"));
            saved.add(new RouteItem("PITX to One Ayala", "₱90", "ETA: 25-35 mins", "Next: 6:00 pm"));
            saved.add(new RouteItem("TriNoma to Clark Airport", "₱250", "ETA: 90-110 mins", "Next: 6:15 pm"));
        } else {
            for (int i = 0; i < state.getInt("count"); i++) {
                saved.add(readRoute(state.getBundle("route" + i)));
            }
        }
    }

    public List<RouteItem> getSaved() { return new ArrayList<>(saved); }

    public boolean isSaved(RouteItem route) {
        for (RouteItem item : saved) {
            if (item.getRouteName().equals(route.getRouteName())) return true;
        }
        return false;
    }

    public void toggle(RouteItem route) {
        if (isSaved(route)) {
            saved.removeIf(item -> item.getRouteName().equals(route.getRouteName()));
        } else {
            saved.add(route);
        }
    }

    public Bundle toBundle() {
        Bundle state = new Bundle();
        state.putInt("count", saved.size());
        for (int i = 0; i < saved.size(); i++) state.putBundle("route" + i, writeRoute(saved.get(i)));
        return state;
    }

    public static Bundle writeRoute(RouteItem route) {
        Bundle state = new Bundle();
        state.putString("name", route.getRouteName());
        state.putString("cost", route.getRouteCost());
        state.putString("eta", route.getEta());
        state.putString("next", route.getNextTrip());
        state.putString("operator", route.getOperator());
        return state;
    }

    public static RouteItem readRoute(Bundle state) {
        return new RouteItem(state.getString("name"), state.getString("cost"),
                state.getString("eta"), state.getString("next"), state.getString("operator"));
    }
}
