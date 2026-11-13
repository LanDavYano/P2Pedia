package com.itismob.s02.mco2.lgroup3.p2pedia;

public class User {
    private String username;
    private String fullName;
    private String email;
    private String mobile;
    private String photoUri;
    private String discountType;
    private String discountStatus;
    private String discountIdInfo;

    public User(String username, String fullName, String email, String mobile) {
        this.username = username;
        this.fullName = fullName;
        this.email = email;
        this.mobile = mobile;
        this.photoUri = null;
        this.discountType = UserManager.DISCOUNT_NONE;
        this.discountStatus = UserManager.STATUS_NONE;
        this.discountIdInfo = "";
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
