package com.itismob.s02.mco2.lgroup3.p2pedia;

import android.content.Context;
import android.content.SharedPreferences;
import android.os.Handler;
import android.os.Looper;
import android.util.Log;
import android.util.Patterns;

import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/*
 * The account API used by the screens. Every call runs UserDatabase on a background thread
 * and gives the answer back on the main thread through a callback (same approach as
 * GeocodingHelper / RouteSearchHelper), so the screens never freeze while hashing or querying.
 *
 * Example:
 *       userManager.login(username, password, rememberMe, result -> {
 *           if (result.isSuccess()) goToMain();
 *       });
 *
 * This device only keeps the session token (SharedPreferences "p2pedia_session").
 * The accounts, sessions and reset codes are in UserDatabase. Reset codes are emailed by EmailCodeSender.
 */
public class UserManager {

    public interface ResultCallback {
        void onResult(AuthResult result);
    }

    public interface UserCallback {
        void onResult(User user);           // null when there is no such user / no valid session
    }

    public interface BooleanCallback {
        void onResult(boolean value);
    }

    public interface RoutesCallback {
        void onResult(List<RouteItem> routes);
    }

    private static final String PREFS_SESSION = "p2pedia_session";
    private static final String KEY_SESSION_TOKEN = "session_token";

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
    private final EmailCodeSender emailSender = new EmailCodeSender();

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

    // SUCCESS (session started) or INVALID_CREDENTIALS
    public void login(String username, String password, boolean rememberMe, ResultCallback callback) {
        runAsync(() -> {
            User user = database.checkCredentials(username, password);
            if (user == null) {
                return AuthResult.failure(AuthResult.Status.INVALID_CREDENTIALS);
            }
            startSession(user, rememberMe);
            return AuthResult.success(user);
        }, callback);
    }

    // "Continue with Google" (account already checked by GoogleSignInHelper).
    // SUCCESS (session started), or USER_NOT_FOUND when this Google account must finish signing up first
    public void loginWithGoogle(GoogleSignInHelper.GoogleAccount account, boolean rememberMe, ResultCallback callback) {
        runAsync(() -> {
            AuthResult found = database.findGoogleUser(account.uid, account.email);
            if (found.isSuccess()) {
                startSession(found.getUser(), rememberMe);
            }
            return found;
        }, callback);
    }

    // "Finish signing up" for a new Google user: creates the account, linked to Google, and logs in.
    // SUCCESS, USERNAME_TAKEN or EMAIL_TAKEN
    public void registerWithGoogle(User user, String googleUid, boolean rememberMe, ResultCallback callback) {
        runAsync(() -> {
            AuthResult created = database.registerGoogleUser(user, googleUid);
            if (created.isSuccess()) {
                startSession(created.getUser(), rememberMe);
            }
            return created;
        }, callback);
    }

    // "Remember me": the user if this device has a remembered session, otherwise null
    public void checkRememberedLogin(UserCallback callback) {
        String token = getSessionToken();
        runUserAsync(() -> {
            User user = database.resumeRememberedSession(token);
            if (user == null) {
                clearSessionToken(token);
            }
            return user;
        }, callback);
    }

    // Quick check without the database: does this device have a session token at all?
    public boolean hasSession() {
        return getSessionToken() != null;
    }

    // The logged-in user, or null if the session ended or expired
    public void getLoggedInUser(UserCallback callback) {
        String token = getSessionToken();
        runUserAsync(() -> {
            User user = database.getSessionUser(token);
            if (user == null) {
                clearSessionToken(token);
            }
            return user;
        }, callback);
    }

    public void logout() {
        String token = getSessionToken();
        sessionPrefs.edit().remove(KEY_SESSION_TOKEN).apply(); // logged out on this device right away
        executor.execute(() -> {
            try {
                database.deleteSession(token);
            } catch (RuntimeException ignored) {
                // the session also expires by itself
            }
        });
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

    /* -------------------------------- Saved Routes -------------------------------- */

    public void getSavedRoutes(String username, RoutesCallback callback) {
        executor.execute(() -> {
            List<RouteItem> routes = database.getSavedRoutes(username);
            mainHandler.post(() -> callback.onResult(routes));
        });
    }

    public void saveRoute(String username, RouteItem route) {
        executor.execute(() -> {
            try {
                database.saveRoute(username, route);
            } catch (RuntimeException ignored) {}
        });
    }

    public void removeSavedRoute(String username, String routeName) {
        executor.execute(() -> {
            try {
                database.removeSavedRoute(username, routeName);
            } catch (RuntimeException ignored) {}
        });
    }

    // SUCCESS or WRONG_OLD_PASSWORD. Other devices are logged out; this one stays logged in.
    public void changePassword(String username, String oldPassword, String newPassword, ResultCallback callback) {
        String token = getSessionToken();
        runAsync(() -> database.changePassword(username, oldPassword, newPassword, token), callback);
    }

    /* -------------------------------- Forgot password -------------------------------- */

    // Saves a new 6-digit code (hashed, 10 minutes) and emails it to the account's email through EmailJS.
    // SUCCESS (the code is NOT given to the screen), USER_NOT_FOUND or SEND_FAILED.
    public void sendEmailResetCode(String username, ResultCallback callback) {
        runAsync(() -> {
            AuthResult created = database.createResetCode(username, UserDatabase.METHOD_EMAIL);
            if (!created.isSuccess()) {
                return created;
            }
            User user = created.getUser();
            try {
                emailSender.sendResetCode(user.getEmail(), user.getFullName(), created.getValue(),
                        (int) (UserDatabase.RESET_CODE_MS / 60000));
            } catch (Exception e) {
                Log.w("UserManager", "Reset email not sent", e);
                database.cancelReset(user.getUsername()); // a code nobody received cannot be used
                return AuthResult.failure(AuthResult.Status.SEND_FAILED);
            }
            return AuthResult.success(user);
        }, callback);
    }

    // SUCCESS with the reset token in getValue(), or CODE_WRONG / CODE_EXPIRED / TOO_MANY_ATTEMPTS
    public void verifyResetCode(String username, String code, ResultCallback callback) {
        runAsync(() -> database.verifyResetCode(username, code), callback);
    }

    // SUCCESS (logged out everywhere) or CODE_EXPIRED
    public void resetPassword(String username, String resetToken, String newPassword, ResultCallback callback) {
        runAsync(() -> {
            AuthResult result = database.resetPassword(username, resetToken, newPassword);
            if (result.isSuccess()) {
                clearSessionToken(getSessionToken());
            }
            return result;
        }, callback);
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

    // Runs on the background thread: replaces any older session on this device with a new one
    private void startSession(User user, boolean rememberMe) {
        database.deleteSession(getSessionToken());
        saveSessionToken(database.createSession(user.getUsername(), rememberMe));
    }

    private String getSessionToken() {
        return sessionPrefs.getString(KEY_SESSION_TOKEN, null);
    }

    private void saveSessionToken(String token) {
        sessionPrefs.edit()
                .putString(KEY_SESSION_TOKEN, token)
                .remove("logged_in_user")   // old keys from before database sessions
                .remove("remember_me")
                .apply();
    }

    // Only clears the saved token if it is still the same one (a newer log-in is left alone)
    private void clearSessionToken(String token) {
        if (token != null && token.equals(getSessionToken())) {
            sessionPrefs.edit().remove(KEY_SESSION_TOKEN).apply();
        }
    }
}
