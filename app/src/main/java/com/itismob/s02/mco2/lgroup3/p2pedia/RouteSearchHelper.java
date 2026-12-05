package com.itismob.s02.mco2.lgroup3.p2pedia;

import android.content.Context;
import android.os.Handler;
import android.os.Looper;

import java.io.IOException;
import java.net.UnknownHostException;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public final class RouteSearchHelper {

    public interface TerminalsLoadedCallback {
        void onTerminalsLoaded(List<Terminal> terminals);
    }

    public interface RouteMatchCallback {
        void onRouteMatched(RouteItem routeItem, String statusBanner);
        void onTerminalMatched(String terminalName, String statusBanner);
        void onNoMatch(String message);
    }

    private final Context appContext;
    private final GeocodingHelper geocodingHelper;
    private final ExecutorService executor = Executors.newSingleThreadExecutor();
    private final Handler mainHandler = new Handler(Looper.getMainLooper());
    private volatile List<Terminal> cachedTerminals;

    public RouteSearchHelper(Context context, GeocodingHelper geocodingHelper) {
        this.appContext = context.getApplicationContext();
        this.geocodingHelper = geocodingHelper;
        this.cachedTerminals = createDefaultSeededTerminals();
    }

    private static List<Terminal> createDefaultSeededTerminals() {
        return Arrays.asList(
                new Terminal("terminal_araneta_cubao", "Araneta City Bus Port (Cubao)",
                        "General Romulo Ave, Cubao, Quezon City", 14.6207, 121.0535),
                new Terminal("terminal_one_ayala", "One Ayala",
                        "Ayala Ave cor. EDSA, Makati, Metro Manila", 14.5504, 121.0282),
                new Terminal("terminal_pitx", "Parañaque Integrated Terminal Exchange (PITX)",
                        "1 Kennedy Rd, Tambo, Parañaque, Metro Manila", 14.5105, 120.9912),
                new Terminal("terminal_sm_north", "SM North EDSA Bus Terminal",
                        "North Ave cor. EDSA, Quezon City, Metro Manila", 14.6565, 121.0305),
                new Terminal("terminal_trinoma", "TriNoma",
                        "EDSA cor. North Ave, Quezon City, Metro Manila", 14.6531, 121.0333),
                new Terminal("terminal_valenzuela_gateway", "Valenzuela Gateway Complex",
                        "Paso de Blas Rd, Valenzuela, Metro Manila", 14.7006, 120.9936)
        );
    }

    public void loadTerminalsAsync(TerminalsLoadedCallback callback) {
        executor.execute(() -> {
            List<Terminal> loaded = geocodingHelper.loadAndEnrichTerminals(appContext);
            if (!loaded.isEmpty()) {
                cachedTerminals = loaded;
            }
            mainHandler.post(() -> callback.onTerminalsLoaded(cachedTerminals));
        });
    }

    public List<GeocodedPlace> getTerminalSuggestions(String query) {
        String q = query == null ? "" : query.trim().toLowerCase(Locale.ROOT);
        List<GeocodedPlace> matches = new ArrayList<>();

        for (Terminal t : cachedTerminals) {
            if (q.isEmpty() || matchesTerminalQuery(t, q)) {
                matches.add(toPlace(t));
            }
        }
        return matches;
    }

    private static boolean matchesTerminalQuery(Terminal t, String queryLower) {
        String nameLower = t.getName().toLowerCase(Locale.ROOT);
        if (nameLower.startsWith(queryLower)) {
            return true;
        }

        String id = t.getId();
        if ("terminal_pitx".equals(id) && "pitx".startsWith(queryLower)) {
            return true;
        }
        if ("terminal_one_ayala".equals(id) && "ayala".startsWith(queryLower)) {
            return true;
        }
        if ("terminal_araneta_cubao".equals(id) && "cubao".startsWith(queryLower)) {
            return true;
        }
        if ("terminal_sm_north".equals(id)
                && ("north edsa".startsWith(queryLower) || "edsa".startsWith(queryLower))) {
            return true;
        }

        if (queryLower.length() >= 3) {
            String[] words = nameLower.split("[\\s()\\-]+");
            for (String w : words) {
                if (w.length() >= 3 && !isGenericTerminalWord(w) && w.startsWith(queryLower)) {
                    return true;
                }
            }
        }
        return false;
    }

    private static boolean isGenericTerminalWord(String word) {
        return "terminal".equals(word)
                || "integrated".equals(word)
                || "exchange".equals(word)
                || "bus".equals(word)
                || "port".equals(word)
                || "city".equals(word)
                || "gateway".equals(word)
                || "complex".equals(word);
    }

    private static GeocodedPlace toPlace(Terminal t) {
        double lat = t.getLatitude() != null ? t.getLatitude() : 0.0;
        double lon = t.getLongitude() != null ? t.getLongitude() : 0.0;
        String sub = t.getAddress() != null ? t.getAddress() : "P2P Bus Terminal";
        return new GeocodedPlace(t.getName(), sub, lat, lon, t);
    }

    public void resolveSearchAsync(
            String fromText,
            GeocodedPlace selectedFrom,
            String toText,
            GeocodedPlace selectedTo,
            RouteMatchCallback callback
    ) {
        executor.execute(() -> {
            try {
                List<Terminal> loaded = geocodingHelper.loadAndEnrichTerminals(appContext);
                if (!loaded.isEmpty()) {
                    cachedTerminals = loaded;
                }

                ResolvedTerminal origin = resolveToTerminal(fromText, selectedFrom);
                ResolvedTerminal destination = resolveToTerminal(toText, selectedTo);

                if (origin != null && destination == null) {
                    String note = buildProximityBanner(origin, null);
                    mainHandler.post(() -> callback.onTerminalMatched(origin.terminal.getName(), note));
                    return;
                }
                if (origin == null && destination != null) {
                    String note = buildProximityBanner(null, destination);
                    mainHandler.post(() -> callback.onTerminalMatched(destination.terminal.getName(), note));
                    return;
                }

                if (origin == null) {
                    mainHandler.post(() -> callback.onNoMatch(
                            "No nearby P2P terminal found. Try another location."));
                    return;
                }

                if (origin.terminal.getId().equals(destination.terminal.getId())) {
                    mainHandler.post(() -> callback.onNoMatch(
                            "Origin and destination both use " + shortTerminalLabel(origin.terminal) + "."));
                    return;
                }

                RouteItem matched = matchRouteBetween(origin.terminal, destination.terminal);
                String combinedNote = buildProximityBanner(origin, destination);
                mainHandler.post(() -> callback.onRouteMatched(matched, combinedNote));

            } catch (UnknownHostException e) {
                mainHandler.post(() -> callback.onNoMatch(
                        "You're offline. Pick a listed terminal or reconnect to search places."));
            } catch (IOException e) {
                mainHandler.post(() -> callback.onNoMatch(
                        "Network error while searching. Check your connection and try again."));
            } catch (Exception e) {
                mainHandler.post(() -> callback.onNoMatch(
                        "Could not complete search. Try selecting a P2P terminal."));
            }
        });
    }

    private ResolvedTerminal resolveToTerminal(String rawText, GeocodedPlace selected) throws Exception {
        if ((rawText == null || rawText.trim().isEmpty()) && selected == null) {
            return null;
        }

        if (selected != null && selected.getLinkedTerminal() != null) {
            return new ResolvedTerminal(selected.getLinkedTerminal(), false);
        }

        String query = rawText != null ? rawText.trim() : selected.getTitle();
        List<Terminal> dbMatches = DirectoryDatabase.getInstance(appContext).searchTerminals(query);
        if (!dbMatches.isEmpty()) {
            return new ResolvedTerminal(dbMatches.get(0), false);
        }

        GeocodedPlace place = selected;
        if (place == null) {
            List<GeocodedPlace> geocoded = geocodingHelper.searchPlacesSync(query);
            if (!geocoded.isEmpty()) {
                place = geocoded.get(0);
            }
        }

        if (place != null) {
            GeocodingHelper.NearestTerminalResult nearest =
                    geocodingHelper.findNearestTerminal(place.getLatitude(), place.getLongitude(), cachedTerminals);
            if (nearest != null) {
                return new ResolvedTerminal(nearest.terminal, true);
            }
        }

        return null;
    }

    private static String buildProximityBanner(ResolvedTerminal origin, ResolvedTerminal destination) {
        boolean usedProximity = (origin != null && origin.usedProximity)
                || (destination != null && destination.usedProximity);
        return usedProximity ? "Matched via nearest P2P terminal(s) to your location." : null;
    }

    private RouteItem matchRouteBetween(Terminal origin, Terminal destination) {
        String fromName = shortTerminalLabel(origin);
        String toName = shortTerminalLabel(destination);
        String routeTitle = fromName + " to " + toName;

        String idPair = origin.getId() + "->" + destination.getId();
        if (idPair.contains("pitx") && idPair.contains("one_ayala")) {
            return new RouteItem(routeTitle, "₱90 (₱72 Student/PWD)", "ETA: 25-35 minutes", "Next trip: 5:45 PM", "RRCG Transport");
        } else if (idPair.contains("trinoma") || idPair.contains("sm_north")) {
            return new RouteItem(routeTitle, "₱110 (₱88 Student/PWD)", "ETA: 40-55 minutes", "Next trip: 6:00 PM", "Froelich Tours");
        } else if (idPair.contains("valenzuela_gateway")) {
            return new RouteItem(routeTitle, "₱95 (₱76 Student/PWD)", "ETA: 35-50 minutes", "Next trip: 5:30 PM", "Precious Grace Transport");
        } else if (idPair.contains("araneta_cubao")) {
            return new RouteItem(routeTitle, "₱100 (₱80 Student/PWD)", "ETA: 30-45 minutes", "Next trip: 5:50 PM", "RRCG Transport");
        }

        return new RouteItem(routeTitle, "₱100 (₱80 Student/PWD)", "ETA: 35-45 minutes", "Next trip: 6:00 PM", "UBE Express");
    }

    private static String shortTerminalLabel(Terminal t) {
        if ("terminal_pitx".equals(t.getId())) return "PITX";
        if ("terminal_araneta_cubao".equals(t.getId())) return "Araneta City (Cubao)";
        if ("terminal_sm_north".equals(t.getId())) return "SM North EDSA";
        return t.getName();
    }

    private static final class ResolvedTerminal {
        final Terminal terminal;
        final boolean usedProximity;

        ResolvedTerminal(Terminal terminal, boolean usedProximity) {
            this.terminal = terminal;
            this.usedProximity = usedProximity;
        }
    }
}