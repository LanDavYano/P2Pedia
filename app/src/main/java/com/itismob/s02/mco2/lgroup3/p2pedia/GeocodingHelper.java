package com.itismob.s02.mco2.lgroup3.p2pedia;

import android.content.Context;
import android.os.Handler;
import android.os.Looper;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.BufferedReader;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.net.HttpURLConnection;
import java.net.URL;
import android.net.Uri;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public final class GeocodingHelper {

    public interface GeocodeCallback {
        void onResults(List<GeocodedPlace> places);
        void onError(String message);
    }

    public static final class NearestTerminalResult {
        public final Terminal terminal;
        public final double distanceKm;

        public NearestTerminalResult(Terminal terminal, double distanceKm) {
            this.terminal = terminal;
            this.distanceKm = distanceKm;
        }
    }

    private static final String NOMINATIM_SEARCH_URL =
            "https://nominatim.openstreetmap.org/search?format=json&addressdetails=1&countrycodes=ph&limit=5&q=";
    private static final String USER_AGENT = "P2Pedia-DLSU-App/1.0 (ITISMOB)";

    private static final Map<String, double[]> SEEDED_COORDS = new HashMap<>();
    private static final Map<String, String> SEEDED_ADDRESSES = new HashMap<>();

    static {
        SEEDED_COORDS.put("terminal_pitx", new double[]{14.5105, 120.9912});
        SEEDED_ADDRESSES.put("terminal_pitx", "1 Kennedy Rd, Tambo, Parañaque, Metro Manila");

        SEEDED_COORDS.put("terminal_one_ayala", new double[]{14.5504, 121.0282});
        SEEDED_ADDRESSES.put("terminal_one_ayala", "Ayala Ave cor. EDSA, Makati, Metro Manila");

        SEEDED_COORDS.put("terminal_trinoma", new double[]{14.6531, 121.0333});
        SEEDED_ADDRESSES.put("terminal_trinoma", "EDSA cor. North Ave, Quezon City, Metro Manila");

        SEEDED_COORDS.put("terminal_araneta_cubao", new double[]{14.6207, 121.0535});
        SEEDED_ADDRESSES.put("terminal_araneta_cubao", "General Romulo Ave, Cubao, Quezon City");

        SEEDED_COORDS.put("terminal_sm_north", new double[]{14.6565, 121.0305});
        SEEDED_ADDRESSES.put("terminal_sm_north", "North Ave cor. EDSA, Quezon City, Metro Manila");

        SEEDED_COORDS.put("terminal_valenzuela_gateway", new double[]{14.7006, 120.9936});
        SEEDED_ADDRESSES.put("terminal_valenzuela_gateway", "Paso de Blas Rd, Valenzuela, Metro Manila");
    }

    private final ExecutorService executor = Executors.newSingleThreadExecutor();
    private final Handler mainHandler = new Handler(Looper.getMainLooper());

    public List<Terminal> loadAndEnrichTerminals(Context context) {
        DirectoryDatabase db = DirectoryDatabase.getInstance(context);
        List<Terminal> terminals = db.getAllTerminals();
        List<Terminal> enriched = new ArrayList<>();

        for (Terminal t : terminals) {
            if (t.getLatitude() == null || t.getLongitude() == null) {
                double[] coords = SEEDED_COORDS.get(t.getId());
                if (coords != null) {
                    String addr = t.getAddress() != null ? t.getAddress() : SEEDED_ADDRESSES.get(t.getId());
                    Terminal updated = new Terminal(t.getId(), t.getName(), addr, coords[0], coords[1]);
                    db.updateTerminal(updated);
                    enriched.add(updated);
                    continue;
                }
            }
            enriched.add(t);
        }
        return enriched;
    }

    public void searchPlacesAsync(String query, GeocodeCallback callback) {
        if (query == null || query.trim().length() < 2) {
            mainHandler.post(() -> callback.onResults(new ArrayList<>()));
            return;
        }

        final String trimmed = query.trim();
        executor.execute(() -> {
            try {
                List<GeocodedPlace> results = searchPlacesSync(trimmed);
                mainHandler.post(() -> callback.onResults(results));
            } catch (Exception e) {
                mainHandler.post(() -> callback.onError(
                        e.getMessage() != null ? e.getMessage() : "Geocoding request failed"));
            }
        });
    }

    public List<GeocodedPlace> searchPlacesSync(String query) throws Exception {
        String encoded = Uri.encode(query);
        URL url = new URL(NOMINATIM_SEARCH_URL + encoded);

        HttpURLConnection conn = (HttpURLConnection) url.openConnection();
        conn.setRequestMethod("GET");
        conn.setRequestProperty("User-Agent", USER_AGENT);
        conn.setRequestProperty("Accept", "application/json");
        conn.setConnectTimeout(6000);
        conn.setReadTimeout(6000);

        int status = conn.getResponseCode();
        InputStream stream = (status >= 200 && status < 300)
                ? conn.getInputStream()
                : conn.getErrorStream();

        StringBuilder response = new StringBuilder();
        if (stream != null) {
            try (BufferedReader reader = new BufferedReader(new InputStreamReader(stream, StandardCharsets.UTF_8))) {
                String line;
                while ((line = reader.readLine()) != null) {
                    response.append(line);
                }
            }
        }
        conn.disconnect();

        if (status < 200 || status >= 300) {
            throw new IllegalStateException("Nominatim HTTP " + status);
        }

        JSONArray array = new JSONArray(response.toString());
        List<GeocodedPlace> places = new ArrayList<>();
        for (int i = 0; i < array.length(); i++) {
            JSONObject obj = array.getJSONObject(i);
            String displayName = obj.optString("display_name", "");
            double lat = Double.parseDouble(obj.getString("lat"));
            double lon = Double.parseDouble(obj.getString("lon"));

            String shortTitle = formatShortTitle(displayName, obj.optString("name", ""));
            places.add(new GeocodedPlace(shortTitle, displayName, lat, lon, null));
        }
        return places;
    }

    public NearestTerminalResult findNearestTerminal(double lat, double lon, List<Terminal> terminals) {
        Terminal closest = null;
        double minDistance = Double.MAX_VALUE;

        for (Terminal t : terminals) {
            if (t.getLatitude() == null || t.getLongitude() == null) {
                continue;
            }
            double dist = haversineKm(lat, lon, t.getLatitude(), t.getLongitude());
            if (dist < minDistance) {
                minDistance = dist;
                closest = t;
            }
        }
        return closest != null ? new NearestTerminalResult(closest, minDistance) : null;
    }

    public static double haversineKm(double lat1, double lon1, double lat2, double lon2) {
        final double R = 6371.0;
        double dLat = Math.toRadians(lat2 - lat1);
        double dLon = Math.toRadians(lon2 - lon1);
        double a = Math.sin(dLat / 2) * Math.sin(dLat / 2)
                + Math.cos(Math.toRadians(lat1)) * Math.cos(Math.toRadians(lat2))
                * Math.sin(dLon / 2) * Math.sin(dLon / 2);
        double c = 2 * Math.atan2(Math.sqrt(a), Math.sqrt(1 - a));
        return R * c;
    }

    private static String formatShortTitle(String displayName, String fallbackName) {
        if (displayName == null || displayName.isEmpty()) {
            return fallbackName;
        }
        String[] parts = displayName.split(",");
        String first = parts[0].trim();
        for (int i = 1; i < parts.length; i++) {
            String candidate = parts[i].trim();
            if (!candidate.isEmpty() && !candidate.matches("\\d+")) {
                return first + ", " + candidate;
            }
        }
        return first;
    }
}