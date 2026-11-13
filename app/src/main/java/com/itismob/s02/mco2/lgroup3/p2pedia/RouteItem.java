package com.itismob.s02.mco2.lgroup3.p2pedia;

public class RouteItem {
    private final String routeName;
    private final String routeCost;
    private final String eta;
    private final String nextTrip;

    public RouteItem(String routeName, String routeCost, String eta, String nextTrip) {
        this.routeName = routeName;
        this.routeCost = routeCost;
        this.eta = eta;
        this.nextTrip = nextTrip;
    }

    public String getRouteName() {
        return routeName;
    }

    public String getRouteCost() {
        return routeCost;
    }

    public String getEta() {
        return eta;
    }

    public String getNextTrip() {
        return nextTrip;
    }
}
