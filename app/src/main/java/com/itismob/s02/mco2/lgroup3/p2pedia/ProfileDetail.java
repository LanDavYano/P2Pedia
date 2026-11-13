package com.itismob.s02.mco2.lgroup3.p2pedia;

/*
 * One row under "Personal details" on the Profile screen (e.g. Email / marc@example.com / verified).
 */
public class ProfileDetail {
    private String label;
    private String value;
    private boolean verified;

    public ProfileDetail(String label, String value, boolean verified) {
        this.label = label;
        this.value = value;
        this.verified = verified;
    }

    public String getLabel() {
        return label;
    }

    public String getValue() {
        return value;
    }

    public boolean isVerified() {
        return verified;
    }
}
