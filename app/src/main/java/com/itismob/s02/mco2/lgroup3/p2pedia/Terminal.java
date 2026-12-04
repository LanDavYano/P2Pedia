package com.itismob.s02.mco2.lgroup3.p2pedia;

/** A terminal record. Unknown location details remain null, not zero coordinates. */
public final class Terminal {
    private final String id, name, address;
    private final Double latitude, longitude;

    public Terminal(String id, String name, String address, Double latitude, Double longitude) {
        this.id = requireText(id, "id");
        this.name = requireText(name, "name");
        this.address = address;
        if ((latitude == null) != (longitude == null)) {
            throw new IllegalArgumentException("Provide both coordinates or neither");
        }
        if (latitude != null && (!Double.isFinite(latitude) || !Double.isFinite(longitude)
                || latitude < -90 || latitude > 90 || longitude < -180 || longitude > 180)) {
            throw new IllegalArgumentException("Invalid coordinates");
        }
        this.latitude = latitude;
        this.longitude = longitude;
    }

    static String requireText(String value, String field) {
        if (value == null || value.trim().isEmpty()) throw new IllegalArgumentException(field + " is required");
        return value.trim();
    }

    public String getId() { return id; }
    public String getName() { return name; }
    public String getAddress() { return address; }
    public Double getLatitude() { return latitude; }
    public Double getLongitude() { return longitude; }
}
