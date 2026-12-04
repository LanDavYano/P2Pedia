package com.itismob.s02.mco2.lgroup3.p2pedia;

/** A bus operator record; optional contact details may be unknown. */
public final class Agency {
    private final String id, name, phone, website;

    public Agency(String id, String name, String phone, String website) {
        this.id = Terminal.requireText(id, "id");
        this.name = Terminal.requireText(name, "name");
        this.phone = phone;
        this.website = website;
    }

    public String getId() { return id; }
    public String getName() { return name; }
    public String getPhone() { return phone; }
    public String getWebsite() { return website; }
}
