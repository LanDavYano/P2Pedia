package com.itismob.s02.mco2.lgroup3.p2pedia;

public class RouteItem {
    private final String routeName;
    private final String routeCost;
    private final String eta;
    private final String nextTrip;
    private final String operator;

    public RouteItem(String routeName, String routeCost, String eta, String nextTrip) {
        this(routeName, routeCost, eta, nextTrip, null);
    }

    public RouteItem(String routeName, String routeCost, String eta, String nextTrip, String operator) {
        this.routeName = routeName;
        this.routeCost = routeCost;
        this.eta = eta;
        this.nextTrip = nextTrip;
        this.operator = operator;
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

    public String getOperator() {
        return operator != null && !operator.isEmpty() ? operator : "Sample P2P bus operator";
    }
}
