package com.itismob.s02.mco2.lgroup3.p2pedia;

import android.content.Context;
import android.content.SharedPreferences;
import android.util.Patterns;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.util.Locale;

public class UserManager {

    private static final String PREFS_USERS = "p2pedia_users";
    private static final String PREFS_SESSION = "p2pedia_session";

    private static final String KEY_LOGGED_IN_USER = "logged_in_user";
    private static final String KEY_REMEMBER_ME = "remember_me";

    private static final String FIELD_PASSWORD = "password";
    private static final String FIELD_FULL_NAME = "full_name";
    private static final String FIELD_EMAIL = "email";
    private static final String FIELD_MOBILE = "mobile";
    private static final String FIELD_PHOTO = "photo_uri";
    private static final String FIELD_DISCOUNT_TYPE = "discount_type";
    private static final String FIELD_DISCOUNT_STATUS = "discount_status";
    private static final String FIELD_DISCOUNT_INFO = "discount_info";
    private static final String FIELD_ROUTE_ALERTS = "route_alerts";

    public static final String DISCOUNT_NONE = "none";
    public static final String DISCOUNT_STUDENT = "student";
    public static final String DISCOUNT_SENIOR = "senior";
    public static final String DISCOUNT_PWD = "pwd";

    public static final String STATUS_NONE = "none";
    public static final String STATUS_PENDING = "pending";
    public static final String STATUS_APPROVED = "approved";

    private final SharedPreferences usersPrefs;
    private final SharedPreferences sessionPrefs;

    public UserManager(Context context) {
        Context appContext = context.getApplicationContext();
        this.usersPrefs = appContext.getSharedPreferences(PREFS_USERS, Context.MODE_PRIVATE);
        this.sessionPrefs = appContext.getSharedPreferences(PREFS_SESSION, Context.MODE_PRIVATE);
    }


    public boolean usernameExists(String username) {
        return usersPrefs.contains(key(username, FIELD_PASSWORD));
    }

    public boolean register(User user, String password) {
        if (usernameExists(user.getUsername())) {
            return false;
        }
        usersPrefs.edit()
                .putString(key(user.getUsername(), FIELD_PASSWORD), hash(user.getUsername(), password))
                .apply();
        saveUser(user);
        return true;
    }

    public User getUser(String username) {
        if (username == null || !usernameExists(username)) {
            return null;
        }
        String normalized = normalize(username);
        User user = new User(
                normalized,
                usersPrefs.getString(key(normalized, FIELD_FULL_NAME), ""),
                usersPrefs.getString(key(normalized, FIELD_EMAIL), ""),
                usersPrefs.getString(key(normalized, FIELD_MOBILE), ""));
        user.setPhotoUri(usersPrefs.getString(key(normalized, FIELD_PHOTO), null));
        user.setDiscountType(usersPrefs.getString(key(normalized, FIELD_DISCOUNT_TYPE), DISCOUNT_NONE));
        user.setDiscountStatus(usersPrefs.getString(key(normalized, FIELD_DISCOUNT_STATUS), STATUS_NONE));
        user.setDiscountIdInfo(usersPrefs.getString(key(normalized, FIELD_DISCOUNT_INFO), ""));
        return user;
    }

    public void saveUser(User user) {
        String u = user.getUsername();
        usersPrefs.edit()
                .putString(key(u, FIELD_FULL_NAME), user.getFullName())
                .putString(key(u, FIELD_EMAIL), user.getEmail())
                .putString(key(u, FIELD_MOBILE), user.getMobile())
                .putString(key(u, FIELD_PHOTO), user.getPhotoUri())
                .putString(key(u, FIELD_DISCOUNT_TYPE), user.getDiscountType())
                .putString(key(u, FIELD_DISCOUNT_STATUS), user.getDiscountStatus())
                .putString(key(u, FIELD_DISCOUNT_INFO), user.getDiscountIdInfo())
                .apply();
    }

    public boolean checkPassword(String username, String password) {
        if (!usernameExists(username)) {
            return false;
        }
        String saved = usersPrefs.getString(key(username, FIELD_PASSWORD), "");
        return saved.equals(hash(username, password));
    }

    public void setPassword(String username, String newPassword) {
        usersPrefs.edit()
                .putString(key(username, FIELD_PASSWORD), hash(username, newPassword))
                .apply();
    }

    public boolean isRouteAlertsOn(String username) {
        return usersPrefs.getBoolean(key(username, FIELD_ROUTE_ALERTS), true);
    }

    public void setRouteAlertsOn(String username, boolean on) {
        usersPrefs.edit().putBoolean(key(username, FIELD_ROUTE_ALERTS), on).apply();
    }

    public void startSession(String username, boolean rememberMe) {
        sessionPrefs.edit()
                .putString(KEY_LOGGED_IN_USER, normalize(username))
                .putBoolean(KEY_REMEMBER_ME, rememberMe)
                .apply();
    }

    public User getLoggedInUser() {
        return getUser(sessionPrefs.getString(KEY_LOGGED_IN_USER, null));
    }

    public boolean shouldAutoLogin() {
        return sessionPrefs.getBoolean(KEY_REMEMBER_ME, false) && getLoggedInUser() != null;
    }

    public void logout() {
        sessionPrefs.edit()
                .remove(KEY_LOGGED_IN_USER)
                .putBoolean(KEY_REMEMBER_ME, false)
                .apply();
    }

    public static boolean isValidUsername(String username) {
        return username.matches("[A-Za-z0-9._]{4,20}");
    }

    public static boolean isValidEmail(String email) {
        return Patterns.EMAIL_ADDRESS.matcher(email).matches();
    }

    public static boolean isValidMobile(String mobile) {
        return mobile.matches("9\\d{9}");
    }

    public static boolean isValidPassword(String password) {
        return password.length() >= 8 && password.matches(".*\\d.*");
    }

    public static String formatMobile(String mobile) {
        if (mobile == null || mobile.length() != 10) {
            return "+63 " + mobile;
        }
        return "+63 " + mobile.substring(0, 3) + " " + mobile.substring(3, 6) + " " + mobile.substring(6);
    }

    public static String maskMobile(String mobile) {
        String last4 = mobile.length() >= 4 ? mobile.substring(mobile.length() - 4) : mobile;
        return "+63 ••• ••• " + last4;
    }

    public static String maskEmail(String email) {
        int at = email.indexOf('@');
        if (at <= 0) {
            return email;
        }
        return email.charAt(0) + "••••" + email.substring(at);
    }

    public static String generateCode() {
        return String.format(Locale.ROOT, "%06d", new SecureRandom().nextInt(1000000));
    }

    private static String normalize(String username) {
        return username.trim().toLowerCase(Locale.ROOT);
    }

    private static String key(String username, String field) {
        return normalize(username) + "." + field;
    }

    private static String hash(String username, String password) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            byte[] bytes = digest.digest((normalize(username) + ":" + password).getBytes(StandardCharsets.UTF_8));
            StringBuilder hex = new StringBuilder();
            for (byte b : bytes) {
                hex.append(String.format(Locale.ROOT, "%02x", b));
            }
            return hex.toString();
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException(e);
        }
    }
}
