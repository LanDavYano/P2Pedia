package com.itismob.s02.mco2.lgroup3.p2pedia;

/*
 * One row of the "users" table in UserDatabase (the password is never kept in this object).
 * Usernames are stored in lowercase, so "Juan.Dela" and "juan.dela" are the same account.
 */
public class User {
    private String username;
    private String fullName;
    private String email;
    private String mobile;
    private String photoUri;
    private String discountType;
    private String discountStatus;
    private String discountIdInfo;
    private boolean routeAlertsOn;
    private long createdAt;      // milliseconds; 0 until the user is saved in the database
    private boolean hasPassword; // false for a Google sign-up that has not set a password yet

    public User(String username, String fullName, String email, String mobile) {
        this.username = username;
        this.fullName = fullName;
        this.email = email;
        this.mobile = mobile;
        this.photoUri = null;
        this.discountType = UserManager.DISCOUNT_NONE;
        this.discountStatus = UserManager.STATUS_NONE;
        this.discountIdInfo = "";
        this.routeAlertsOn = true;
        this.createdAt = 0;
        this.hasPassword = true;
    }

    // A separate copy, so a screen can edit it and keep the original if saving fails
    public User copy() {
        User copy = new User(username, fullName, email, mobile);
        copy.photoUri = photoUri;
        copy.discountType = discountType;
        copy.discountStatus = discountStatus;
        copy.discountIdInfo = discountIdInfo;
        copy.routeAlertsOn = routeAlertsOn;
        copy.createdAt = createdAt;
        copy.hasPassword = hasPassword;
        return copy;
    }

    public String getUsername() {
        return username;
    }

    public String getFullName() {
        return fullName;
    }

    public void setFullName(String fullName) {
        this.fullName = fullName;
    }

    public String getEmail() {
        return email;
    }

    public void setEmail(String email) {
        this.email = email;
    }

    public String getMobile() {
        return mobile;
    }

    public void setMobile(String mobile) {
        this.mobile = mobile;
    }

    public String getPhotoUri() {
        return photoUri;
    }

    public void setPhotoUri(String photoUri) {
        this.photoUri = photoUri;
    }

    public String getDiscountType() {
        return discountType;
    }

    public void setDiscountType(String discountType) {
        this.discountType = discountType;
    }

    public String getDiscountStatus() {
        return discountStatus;
    }

    public void setDiscountStatus(String discountStatus) {
        this.discountStatus = discountStatus;
    }

    public String getDiscountIdInfo() {
        return discountIdInfo;
    }

    public void setDiscountIdInfo(String discountIdInfo) {
        this.discountIdInfo = discountIdInfo;
    }

    public boolean isRouteAlertsOn() {
        return routeAlertsOn;
    }

    public void setRouteAlertsOn(boolean routeAlertsOn) {
        this.routeAlertsOn = routeAlertsOn;
    }

    public long getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(long createdAt) {
        this.createdAt = createdAt;
    }

    public boolean hasPassword() {
        return hasPassword;
    }

    public void setHasPassword(boolean hasPassword) {
        this.hasPassword = hasPassword;
    }

    public String getInitials() {
        String[] parts = fullName.trim().split("\\s+");
        if (parts.length == 0 || parts[0].isEmpty()) {
            return "?";
        }
        String first = parts[0].substring(0, 1);
        String last = parts.length > 1 ? parts[parts.length - 1].substring(0, 1) : "";
        return (first + last).toUpperCase();
    }

    public String getShortName() {
        String[] parts = fullName.trim().split("\\s+");
        if (parts.length <= 2) {
            return fullName.trim();
        }
        return parts[0] + " " + parts[parts.length - 1];
    }
}
