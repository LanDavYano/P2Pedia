package com.itismob.s02.mco2.lgroup3.p2pedia;

import android.content.Context;
import android.os.Bundle;
import java.util.ArrayList;
import java.util.List;

/** Manages bookmark state for the current logged-in user. */
public class RoutePreviewState {
    private final List<RouteItem> saved = new ArrayList<>();
    private String username;

    public RoutePreviewState(Bundle state) {
        if (state != null) {
            username = state.getString("username");
            for (int i = 0; i < state.getInt("count"); i++) {
                saved.add(readRoute(state.getBundle("route" + i)));
            }
        }
    }

    public void setUsername(String username) {
        this.username = username;
    }

    public String getUsername() {
        return username;
    }

    public void setSavedRoutes(List<RouteItem> routes) {
        saved.clear();
        if (routes != null) {
            saved.addAll(routes);
        }
    }

    public List<RouteItem> getSaved() { return new ArrayList<>(saved); }

    public boolean isSaved(RouteItem route) {
        if (route == null) return false;
        for (RouteItem item : saved) {
            if (item.getRouteName().equals(route.getRouteName())) return true;
        }
        return false;
    }

    public void toggle(RouteItem route, Context context) {
        if (route == null) return;
        boolean currentlySaved = isSaved(route);
        if (currentlySaved) {
            saved.removeIf(item -> item.getRouteName().equals(route.getRouteName()));
            if (username != null && context != null) {
                new UserManager(context).removeSavedRoute(username, route.getRouteName());
            }
        } else {
            saved.add(route);
            if (username != null && context != null) {
                new UserManager(context).saveRoute(username, route);
            }
        }
    }

    public Bundle toBundle() {
        Bundle state = new Bundle();
        state.putString("username", username);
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