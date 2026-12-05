package com.itismob.s02.mco2.lgroup3.p2pedia;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

public final class GeocodedPlace {
    private final String title;
    private final String subtitle;
    private final double latitude;
    private final double longitude;
    @Nullable
    private final Terminal linkedTerminal;

    public GeocodedPlace(String title, String subtitle, double latitude, double longitude, @Nullable Terminal linkedTerminal) {
        this.title = title;
        this.subtitle = subtitle;
        this.latitude = latitude;
        this.longitude = longitude;
        this.linkedTerminal = linkedTerminal;
    }

    public String getTitle() {
        return title;
    }

    public String getSubtitle() {
        return subtitle;
    }

    public double getLatitude() {
        return latitude;
    }

    public double getLongitude() {
        return longitude;
    }

    @Nullable
    public Terminal getLinkedTerminal() {
        return linkedTerminal;
    }

    public boolean isTerminal() {
        return linkedTerminal != null;
    }

    @NonNull
    @Override
    public String toString() {
        return title;
    }
}