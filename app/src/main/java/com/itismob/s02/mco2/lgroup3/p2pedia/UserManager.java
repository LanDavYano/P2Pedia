package com.itismob.s02.mco2.lgroup3.p2pedia;

import android.content.Context;
import android.content.SharedPreferences;
import android.os.Handler;
import android.os.Looper;
import android.util.Patterns;

import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/*
 * The account API used by the screens. Every database call runs UserDatabase on a background
 * thread and gives the answer back on the main thread through a callback (same approach as
 * GeocodingHelper / RouteSearchHelper), so the screens never freeze while hashing or querying.
 *
 * Example:
 *       userManager.login(username, password, rememberMe, result -> {
 *           if (result.isSuccess()) goToMain();
 *       });
 *
 * Accounts are in UserDatabase. This device remembers who is logged in
 * (SharedPreferences "p2pedia_session").
 */
public class UserManager {

    public interface ResultCallback {
        void onResult(AuthResult result);
    }

    public interface UserCallback {
        void onResult(User user);           // null when there is no such user / nobody logged in
    }

    public interface BooleanCallback {
        void onResult(boolean value);
    }

    private static final String PREFS_SESSION = "p2pedia_session";
    private static final String KEY_LOGGED_IN_USER = "logged_in_user";
    private static final String KEY_REMEMBER_ME = "remember_me";

    public static final String DISCOUNT_NONE = "none";
    public static final String DISCOUNT_STUDENT = "student";
    public static final String DISCOUNT_SENIOR = "senior";
    public static final String DISCOUNT_PWD = "pwd";

    public static final String STATUS_NONE = "none";
    public static final String STATUS_PENDING = "pending";
    public static final String STATUS_APPROVED = "approved";

    // One background thread for all account work, so writes happen one at a time
    private static final ExecutorService executor = Executors.newSingleThreadExecutor();
    private static final Handler mainHandler = new Handler(Looper.getMainLooper());

    private final UserDatabase database;
    private final SharedPreferences sessionPrefs;

    public UserManager(Context context) {
        Context appContext = context.getApplicationContext();
        this.database = UserDatabase.getInstance(appContext);
        this.sessionPrefs = appContext.getSharedPreferences(PREFS_SESSION, Context.MODE_PRIVATE);
    }

    /* ------------------------------- Register / Log in ------------------------------- */

    // SUCCESS, USERNAME_TAKEN or EMAIL_TAKEN
    public void register(User user, String password, ResultCallback callback) {
        runAsync(() -> database.registerUser(user, password), callback);
    }

    // SUCCESS (now logged in) or INVALID_CREDENTIALS
    public void login(String username, String password, boolean rememberMe, ResultCallback callback) {
        runAsync(() -> {
            User user = database.checkCredentials(username, password);
            if (user == null) {
                return AuthResult.failure(AuthResult.Status.INVALID_CREDENTIALS);
            }
            sessionPrefs.edit()
                    .putString(KEY_LOGGED_IN_USER, user.getUsername())
                    .putBoolean(KEY_REMEMBER_ME, rememberMe)
                    .apply();
            return AuthResult.success(user);
        }, callback);
    }

    // Quick check without the database: is someone logged in on this device?
    public boolean hasSession() {
        return sessionPrefs.getString(KEY_LOGGED_IN_USER, null) != null;
    }

    // "Remember me" was ticked at the last log in
    public boolean shouldAutoLogin() {
        return sessionPrefs.getBoolean(KEY_REMEMBER_ME, false) && hasSession();
    }

    // The logged-in user from the database, or null (then this device is logged out)
    public void getLoggedInUser(UserCallback callback) {
        String username = sessionPrefs.getString(KEY_LOGGED_IN_USER, null);
        runUserAsync(() -> {
            User user = database.getUser(username);
            if (user == null) {
                logout(); // e.g. an account saved before the database existed
            }
            return user;
        }, callback);
    }

    public void logout() {
        sessionPrefs.edit()
                .remove(KEY_LOGGED_IN_USER)
                .putBoolean(KEY_REMEMBER_ME, false)
                .apply();
    }

    /* ------------------------------------ Profile ------------------------------------ */

    public void getUser(String username, UserCallback callback) {
        runUserAsync(() -> database.getUser(username), callback);
    }

    // SUCCESS, EMAIL_TAKEN or USER_NOT_FOUND
    public void saveUser(User user, ResultCallback callback) {
        runAsync(() -> database.updateProfile(user), callback);
    }

    // true when no other account uses this email
    public void checkEmailAvailable(String email, String exceptUsername, BooleanCallback callback) {
        executor.execute(() -> {
            boolean available;
            try {
                available = !database.isEmailTaken(email, exceptUsername);
            } catch (RuntimeException e) {
                available = true; // updateProfile checks again when saving
            }
            final boolean answer = available;
            mainHandler.post(() -> callback.onResult(answer));
        });
    }

    public void setRouteAlertsOn(String username, boolean on) {
        executor.execute(() -> {
            try {
                database.setRouteAlerts(username, on);
            } catch (RuntimeException ignored) {
                // the switch shows the saved value again on the next refresh
            }
        });
    }

    // SUCCESS or WRONG_OLD_PASSWORD
    public void changePassword(String username, String oldPassword, String newPassword, ResultCallback callback) {
        runAsync(() -> database.changePassword(username, oldPassword, newPassword), callback);
    }

    // New password after the reset code (Forgot password). SUCCESS or USER_NOT_FOUND
    public void setPassword(String username, String newPassword, ResultCallback callback) {
        runAsync(() -> database.setPassword(username, newPassword), callback);
    }

    /* ----------------------------- Validation / formatting ----------------------------- */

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
        return PasswordHasher.newCode();
    }

    /* ------------------------------------- Helpers ------------------------------------- */

    private interface Task<T> {
        T run();
    }

    // Runs the task on the background thread; a database error becomes AuthResult ERROR
    private void runAsync(Task<AuthResult> task, ResultCallback callback) {
        executor.execute(() -> {
            AuthResult result;
            try {
                result = task.run();
            } catch (RuntimeException e) {
                result = AuthResult.failure(AuthResult.Status.ERROR);
            }
            final AuthResult answer = result;
            mainHandler.post(() -> callback.onResult(answer));
        });
    }

    // Same, for calls that answer with a User (null on error)
    private void runUserAsync(Task<User> task, UserCallback callback) {
        executor.execute(() -> {
            User user;
            try {
                user = task.run();
            } catch (RuntimeException e) {
                user = null;
            }
            final User answer = user;
            mainHandler.post(() -> callback.onResult(answer));
        });
    }
}
