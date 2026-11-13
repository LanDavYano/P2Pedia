package com.itismob.s02.mco2.lgroup3.p2pedia;

/*
 * One choice on the "Other ways to log in" screen (Google, Facebook, Apple).
 */
public class LoginOption {
    private String providerName;  // "Google"
    private String badgeLetter;   // "G"
    private String domain;        // "accounts.google.com"

    public LoginOption(String providerName, String badgeLetter, String domain) {
        this.providerName = providerName;
        this.badgeLetter = badgeLetter;
        this.domain = domain;
    }

    public String getProviderName() {
        return providerName;
    }

    public String getBadgeLetter() {
        return badgeLetter;
    }

    public String getDomain() {
        return domain;
    }
}
