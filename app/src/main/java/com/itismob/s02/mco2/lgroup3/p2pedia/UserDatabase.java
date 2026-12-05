package com.itismob.s02.mco2.lgroup3.p2pedia;

import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteConstraintException;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteOpenHelper;
import androidx.annotation.WorkerThread;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * Local user/account storage: accounts, log-in sessions ("Remember me"), password resets and the
 * Google account linked to each P2Pedia account ("Continue with Google").
 * Same approach as DirectoryDatabase: call database methods on a background executor
 * (UserManager does this). Uses its own file, separate from the terminal/agency directory.
 *
 * Passwords are stored only as salted PBKDF2 hashes, and session tokens / reset codes only as
 * SHA-256 hashes (see PasswordHasher). Usernames are stored in lowercase.
 */
public final class UserDatabase extends SQLiteOpenHelper {
    private static final String DATABASE_NAME = "p2pedia_users.db";
    // 1 = users (SCRUM-10). 2 = + sessions and password_resets (SCRUM-11). 3 = + users.google_uid (Google login)
    // 4 = + users.has_password (Google sign-ups start without a password they know). 5 = + saved_routes (per-account bookmarks)
    private static final int DATABASE_VERSION = 5;
    private static volatile UserDatabase instance;

    // How long things stay valid
    static final long REMEMBERED_SESSION_MS = 30L * 24 * 60 * 60 * 1000; // "Remember me": 30 days, renewed on each launch
    static final long SESSION_MS = 12L * 60 * 60 * 1000;                 // without "Remember me": 12 hours, ends on next launch
    static final long RESET_CODE_MS = 10L * 60 * 1000;                   // reset code: 10 minutes
    static final long RESET_TOKEN_MS = 10L * 60 * 1000;                  // time to set the new password after the code
    static final int MAX_CODE_ATTEMPTS = 5;

    public static final String METHOD_SMS = "sms";
    public static final String METHOD_EMAIL = "email";

    private static final String[] USER_COLUMNS = {"username", "full_name", "email", "mobile", "photo_uri",
            "discount_type", "discount_status", "discount_info", "route_alerts", "created_at", "has_password"};

    public static UserDatabase getInstance(Context context) {
        if (instance == null) {
            synchronized (UserDatabase.class) {
                if (instance == null) instance = new UserDatabase(context, DATABASE_NAME);
            }
        }
        return instance;
    }

    // Package-private for isolated tests. Passing null creates an in-memory database.
    UserDatabase(Context context, String databaseName) {
        super(context.getApplicationContext(), databaseName, null, DATABASE_VERSION);
    }

    @Override public void onConfigure(SQLiteDatabase db) {
        // Needed for ON DELETE CASCADE (deleting a user also deletes their sessions and resets)
        db.setForeignKeyConstraintsEnabled(true);
    }

    @Override public void onCreate(SQLiteDatabase db) {
        db.execSQL("CREATE TABLE users ("
                + "username TEXT PRIMARY KEY NOT NULL CHECK(length(username) BETWEEN 4 AND 20 AND username = lower(username)), "
                + "full_name TEXT NOT NULL CHECK(length(trim(full_name)) > 0), "
                + "email TEXT NOT NULL UNIQUE COLLATE NOCASE CHECK(length(trim(email)) > 0), "
                + "mobile TEXT NOT NULL CHECK(length(mobile) = 10), "
                + "password_hash TEXT NOT NULL, password_salt TEXT NOT NULL, "
                + "photo_uri TEXT, "
                + "discount_type TEXT NOT NULL DEFAULT 'none' CHECK(discount_type IN ('none', 'student', 'senior', 'pwd')), "
                + "discount_status TEXT NOT NULL DEFAULT 'none' CHECK(discount_status IN ('none', 'pending', 'approved')), "
                + "discount_info TEXT NOT NULL DEFAULT '', "
                + "route_alerts INTEGER NOT NULL DEFAULT 1 CHECK(route_alerts IN (0, 1)), "
                + "created_at INTEGER NOT NULL, updated_at INTEGER NOT NULL, "
                + "google_uid TEXT, "                      // Firebase ID of the linked Google account
                + "has_password INTEGER NOT NULL DEFAULT 1 CHECK(has_password IN (0, 1)))"); // 0 = Google sign-up, no password yet
        createSessionAndResetTables(db);
        createGoogleIndex(db);
        createSavedRoutesTable(db);
    }

    // Version 3: at most one P2Pedia account per Google account (NULLs are allowed many times)
    private static void createGoogleIndex(SQLiteDatabase db) {
        db.execSQL("CREATE UNIQUE INDEX user_google_index ON users(google_uid)");
    }

    // Version 5 table: saved routes per user
    private static void createSavedRoutesTable(SQLiteDatabase db) {
        db.execSQL("CREATE TABLE saved_routes ("
                + "id INTEGER PRIMARY KEY AUTOINCREMENT, "
                + "username TEXT NOT NULL REFERENCES users(username) ON DELETE CASCADE, "
                + "route_name TEXT NOT NULL, "
                + "route_cost TEXT, "
                + "eta TEXT, "
                + "next_trip TEXT, "
                + "operator TEXT, "
                + "UNIQUE(username, route_name))");
        db.execSQL("CREATE INDEX saved_route_user_index ON saved_routes(username)");
    }

    // Version 2 tables. Also run by onUpgrade for phones that already have the version 1 file.
    private static void createSessionAndResetTables(SQLiteDatabase db) {
        // One row per logged-in device. The device keeps the token; the table keeps its hash.
        db.execSQL("CREATE TABLE sessions ("
                + "token_hash TEXT PRIMARY KEY NOT NULL, "
                + "username TEXT NOT NULL REFERENCES users(username) ON DELETE CASCADE, "
                + "remember_me INTEGER NOT NULL CHECK(remember_me IN (0, 1)), "
                + "created_at INTEGER NOT NULL, expires_at INTEGER NOT NULL)");
        db.execSQL("CREATE INDEX session_user_index ON sessions(username)");
        // At most one active reset per user; requesting a new code replaces the old one.
        db.execSQL("CREATE TABLE password_resets ("
                + "username TEXT PRIMARY KEY NOT NULL REFERENCES users(username) ON DELETE CASCADE, "
                + "method TEXT NOT NULL CHECK(method IN ('sms', 'email')), "
                + "code_hash TEXT, "                      // null once the code has been used
                + "code_expires_at INTEGER NOT NULL, "
                + "attempts INTEGER NOT NULL DEFAULT 0, "
                + "reset_token_hash TEXT, "               // set after the right code is entered
                + "token_expires_at INTEGER)");
    }

    @Override public void onUpgrade(SQLiteDatabase db, int oldVersion, int newVersion) {
        // Explicit migrations; registered accounts are kept. Add a step here when raising DATABASE_VERSION.
        if (oldVersion < 2) {
            createSessionAndResetTables(db);   // 1 -> 2: Remember me sessions and password resets
        }
        if (oldVersion < 3) {
            db.execSQL("ALTER TABLE users ADD COLUMN google_uid TEXT");   // 2 -> 3: Google login
            createGoogleIndex(db);
        }
        if (oldVersion < 4) {
            // 3 -> 4: existing accounts keep their password (Google sign-ups from v3 can use Forgot password)
            db.execSQL("ALTER TABLE users ADD COLUMN has_password INTEGER NOT NULL DEFAULT 1 CHECK(has_password IN (0, 1))");
        }
        if (oldVersion < 5) {
            createSavedRoutesTable(db);   // 4 -> 5: saved routes per user
        }
        if (newVersion > 5) {
            // Fail safely instead of dropping tables and losing registered accounts.
            throw new IllegalStateException("Missing user database migration from " + oldVersion + " to " + newVersion);
        }
    }

    /* ------------------------------------ Users ------------------------------------ */

    /** SUCCESS with the saved user, USERNAME_TAKEN or EMAIL_TAKEN. */
    @WorkerThread public AuthResult registerUser(User user, String password) {
        String username = normalizeUsername(user.getUsername());
        if (usernameExists(username)) return AuthResult.failure(AuthResult.Status.USERNAME_TAKEN);
        if (isEmailTaken(user.getEmail(), null)) return AuthResult.failure(AuthResult.Status.EMAIL_TAKEN);

        long now = now();
        String salt = PasswordHasher.newSalt();
        ContentValues values = profileValues(user);
        values.put("username", username);
        values.put("password_hash", PasswordHasher.hashPassword(password, salt));
        values.put("password_salt", salt);
        values.put("created_at", now);
        values.put("updated_at", now);
        try {
            getWritableDatabase().insertOrThrow("users", null, values);
        } catch (SQLiteConstraintException e) {
            // Duplicate username or email never replaces the existing account
            return AuthResult.failure(usernameExists(username)
                    ? AuthResult.Status.USERNAME_TAKEN : AuthResult.Status.EMAIL_TAKEN);
        }
        return AuthResult.success(getUser(username));
    }

    /** Accepts a username or an email (usernames never contain "@"). Returns null when absent. */
    @WorkerThread public User getUser(String usernameOrEmail) {
        String username = resolveUsername(usernameOrEmail);
        if (username == null) return null;
        try (Cursor cursor = getReadableDatabase().query("users", USER_COLUMNS, "username = ?",
                new String[]{username}, null, null, null)) {
            return cursor.moveToFirst() ? readUser(cursor) : null;
        }
    }

    /** "Juan.Dela" -> "juan.dela"; "Juan@Gmail.com" -> the username of that email's account (or null). */
    @WorkerThread String resolveUsername(String usernameOrEmail) {
        if (isBlank(usernameOrEmail)) return null;
        String value = usernameOrEmail.trim();
        if (!value.contains("@")) return normalizeUsername(value);
        try (Cursor cursor = getReadableDatabase().query("users", new String[]{"username"}, "email = ?",
                new String[]{value}, null, null, null)) {
            return cursor.moveToFirst() ? cursor.getString(0) : null;
        }
    }

    @WorkerThread public boolean usernameExists(String username) {
        if (isBlank(username)) return false;
        return count("SELECT COUNT(*) FROM users WHERE username = ?", normalizeUsername(username)) > 0;
    }

    /** True when another account (not exceptUsername) already uses this email. Case-insensitive. */
    @WorkerThread public boolean isEmailTaken(String email, String exceptUsername) {
        if (isBlank(email)) return false;
        String except = exceptUsername == null ? "" : normalizeUsername(exceptUsername);
        return count("SELECT COUNT(*) FROM users WHERE email = ? AND username <> ?", email.trim(), except) > 0;
    }

    /** Saves name, email, mobile, photo and discount fields. SUCCESS, EMAIL_TAKEN or USER_NOT_FOUND. */
    @WorkerThread public AuthResult updateProfile(User user) {
        String username = normalizeUsername(user.getUsername());
        if (isEmailTaken(user.getEmail(), username)) return AuthResult.failure(AuthResult.Status.EMAIL_TAKEN);
        ContentValues values = profileValues(user);
        values.put("updated_at", now());
        try {
            if (getWritableDatabase().update("users", values, "username = ?", new String[]{username}) != 1) {
                return AuthResult.failure(AuthResult.Status.USER_NOT_FOUND);
            }
        } catch (SQLiteConstraintException e) {
            return AuthResult.failure(AuthResult.Status.EMAIL_TAKEN);
        }
        return AuthResult.success(getUser(username));
    }

    @WorkerThread public boolean setRouteAlerts(String username, boolean on) {
        ContentValues values = new ContentValues();
        values.put("route_alerts", on ? 1 : 0);
        values.put("updated_at", now());
        return getWritableDatabase().update("users", values, "username = ?",
                new String[]{normalizeUsername(username)}) == 1;
    }

    /** Deletes the account; its sessions and password resets are deleted with it (ON DELETE CASCADE). */
    @WorkerThread public boolean deleteUser(String username) {
        return getWritableDatabase().delete("users", "username = ?", new String[]{normalizeUsername(username)}) == 1;
    }

    /**
     * The user when the username (or email) and password match, otherwise null.
     * Accounts made with Google that never set a password cannot log in with a password.
     */
    @WorkerThread public User checkCredentials(String usernameOrEmail, String password) {
        String username = resolveUsername(usernameOrEmail);
        if (username == null || password == null) return null;
        try (Cursor cursor = getReadableDatabase().query("users",
                new String[]{"password_hash", "password_salt", "has_password"},
                "username = ?", new String[]{username}, null, null, null)) {
            if (!cursor.moveToFirst() || cursor.getInt(2) != 1
                    || !PasswordHasher.matches(password, cursor.getString(1), cursor.getString(0))) {
                return null;
            }
        }
        return getUser(username);
    }

    /**
     * SUCCESS, or WRONG_OLD_PASSWORD. Logs out every other device; keepToken's session stays.
     * A Google sign-up without a password sets its first password here (oldPassword is ignored).
     */
    @WorkerThread public AuthResult changePassword(String username, String oldPassword, String newPassword, String keepToken) {
        User user = getUser(username);
        if (user == null) return AuthResult.failure(AuthResult.Status.USER_NOT_FOUND);
        if (user.hasPassword() && checkCredentials(username, oldPassword) == null) {
            return AuthResult.failure(AuthResult.Status.WRONG_OLD_PASSWORD);
        }
        String normalized = normalizeUsername(username);
        SQLiteDatabase db = getWritableDatabase();
        db.beginTransaction();
        try {
            savePassword(db, normalized, newPassword);
            String keepHash = keepToken == null ? "" : PasswordHasher.sha256(keepToken);
            db.delete("sessions", "username = ? AND token_hash <> ?", new String[]{normalized, keepHash});
            db.setTransactionSuccessful();
        } finally {
            db.endTransaction();
        }
        return AuthResult.success(getUser(normalized));
    }

    /* ---------------------------------- Google login ---------------------------------- */

    /**
     * Finds the P2Pedia account for a verified Google account: first by its Google ID, then by email
     * (a registered account with the same email is linked to Google on its first Google login).
     * SUCCESS with the user, or USER_NOT_FOUND when this Google account needs to finish signing up.
     */
    @WorkerThread public AuthResult findGoogleUser(String googleUid, String email) {
        if (isBlank(googleUid)) return AuthResult.failure(AuthResult.Status.USER_NOT_FOUND);
        String username = null;
        try (Cursor cursor = getReadableDatabase().query("users", new String[]{"username"},
                "google_uid = ?", new String[]{googleUid}, null, null, null)) {
            if (cursor.moveToFirst()) username = cursor.getString(0);
        }
        if (username == null && !isBlank(email)) {
            try (Cursor cursor = getReadableDatabase().query("users", new String[]{"username"},
                    "email = ? AND google_uid IS NULL", new String[]{email.trim()}, null, null, null)) {
                if (cursor.moveToFirst()) username = cursor.getString(0);
            }
            if (username != null) {
                ContentValues values = new ContentValues();
                values.put("google_uid", googleUid);
                values.put("updated_at", now());
                getWritableDatabase().update("users", values, "username = ?", new String[]{username});
            }
        }
        return username == null ? AuthResult.failure(AuthResult.Status.USER_NOT_FOUND)
                : AuthResult.success(getUser(username));
    }

    /**
     * Creates an account for a Google user (after "Finish signing up"). The username is made from the
     * email automatically, and the account has no password yet (has_password = 0): the user logs in
     * with Google, or sets a password in Change password and then also logs in with email/username.
     * SUCCESS with the saved user, or EMAIL_TAKEN.
     */
    @WorkerThread public AuthResult registerGoogleUser(User user, String googleUid) {
        SQLiteDatabase db = getWritableDatabase();
        String username;
        db.beginTransaction();   // the account and its Google link are saved together, or not at all
        try {
            // The username is made from the email automatically (juan.delacruz, juan.delacruz2, ...)
            username = uniqueUsername(user.getEmail());
            User withUsername = new User(username, user.getFullName(), user.getEmail(), user.getMobile());
            AuthResult result = registerUser(withUsername, PasswordHasher.newToken());
            if (!result.isSuccess()) return result;
            ContentValues values = new ContentValues();
            values.put("google_uid", googleUid);
            values.put("has_password", 0);   // the random password is never shown; they set one later
            db.update("users", values, "username = ?", new String[]{username});
            db.setTransactionSuccessful();
        } catch (SQLiteConstraintException e) {
            // This Google account is already linked to another P2Pedia account
            return AuthResult.failure(AuthResult.Status.EMAIL_TAKEN);
        } finally {
            db.endTransaction();
        }
        return AuthResult.success(getUser(username));
    }

    /** A free username made from the email: 4-20 lowercase letters, numbers, dots or underscores. */
    @WorkerThread String uniqueUsername(String email) {
        String base = email == null ? "" : email.trim().toLowerCase(Locale.ROOT);
        int at = base.indexOf('@');
        if (at >= 0) base = base.substring(0, at);
        base = base.replaceAll("[^a-z0-9._]", "");
        while (base.length() < 4) base = base + "0";
        if (base.length() > 20) base = base.substring(0, 20);
        String candidate = base;
        for (int n = 2; usernameExists(candidate); n++) {
            String suffix = String.valueOf(n);
            candidate = base.substring(0, Math.min(base.length(), 20 - suffix.length())) + suffix;
        }
        return candidate;
    }

    /* ------------------------------ Sessions (Remember me) ------------------------------ */

    /** Starts a log-in session and returns its token (to keep on the device). */
    @WorkerThread public String createSession(String username, boolean rememberMe) {
        long now = now();
        String token = PasswordHasher.newToken();
        SQLiteDatabase db = getWritableDatabase();
        db.delete("sessions", "expires_at <= ?", new String[]{String.valueOf(now)}); // clean up old ones
        ContentValues values = new ContentValues();
        values.put("token_hash", PasswordHasher.sha256(token));
        values.put("username", normalizeUsername(username));
        values.put("remember_me", rememberMe ? 1 : 0);
        values.put("created_at", now);
        values.put("expires_at", now + (rememberMe ? REMEMBERED_SESSION_MS : SESSION_MS));
        db.insertOrThrow("sessions", null, values);
        return token;
    }

    /** The user of a session that has not expired, otherwise null. */
    @WorkerThread public User getSessionUser(String token) {
        if (isBlank(token)) return null;
        try (Cursor cursor = getReadableDatabase().rawQuery(
                "SELECT username FROM sessions WHERE token_hash = ? AND expires_at > ?",
                new String[]{PasswordHasher.sha256(token), String.valueOf(now())})) {
            return cursor.moveToFirst() ? getUser(cursor.getString(0)) : null;
        }
    }

    /**
     * Used when the app starts. A "Remember me" session that has not expired is renewed for another
     * 30 days and its user is returned. Any other session (not remembered, or expired) is ended: null.
     */
    @WorkerThread public User resumeRememberedSession(String token) {
        if (isBlank(token)) return null;
        String tokenHash = PasswordHasher.sha256(token);
        long now = now();
        String username = null;
        try (Cursor cursor = getReadableDatabase().rawQuery(
                "SELECT username FROM sessions WHERE token_hash = ? AND remember_me = 1 AND expires_at > ?",
                new String[]{tokenHash, String.valueOf(now)})) {
            if (cursor.moveToFirst()) username = cursor.getString(0);
        }
        if (username == null) {
            deleteSession(token);
            return null;
        }
        ContentValues values = new ContentValues();
        values.put("expires_at", now + REMEMBERED_SESSION_MS);
        getWritableDatabase().update("sessions", values, "token_hash = ?", new String[]{tokenHash});
        return getUser(username);
    }

    @WorkerThread public boolean deleteSession(String token) {
        if (isBlank(token)) return false;
        return getWritableDatabase().delete("sessions", "token_hash = ?",
                new String[]{PasswordHasher.sha256(token)}) == 1;
    }

    /* ---------------------------------- Forgot password ---------------------------------- */

    /**
     * Creates a new 6-digit code (replacing any earlier one) that is valid for 10 minutes.
     * SUCCESS with the user and the code in getValue(), or USER_NOT_FOUND.
     */
    @WorkerThread public AuthResult createResetCode(String username, String method) {
        User user = getUser(username);
        if (user == null) return AuthResult.failure(AuthResult.Status.USER_NOT_FOUND);

        String code = PasswordHasher.newCode();
        ContentValues values = new ContentValues();
        values.put("username", user.getUsername());
        values.put("method", METHOD_EMAIL.equals(method) ? METHOD_EMAIL : METHOD_SMS);
        values.put("code_hash", codeHash(user.getUsername(), code));
        values.put("code_expires_at", now() + RESET_CODE_MS);
        values.put("attempts", 0);
        values.putNull("reset_token_hash");
        values.putNull("token_expires_at");
        getWritableDatabase().insertWithOnConflict("password_resets", null, values, SQLiteDatabase.CONFLICT_REPLACE);
        return AuthResult.success(user, code);
    }

    /**
     * Checks a reset code. SUCCESS with a one-time reset token in getValue(); or CODE_WRONG,
     * CODE_EXPIRED (expired, already used, or never requested) or TOO_MANY_ATTEMPTS.
     */
    @WorkerThread public AuthResult verifyResetCode(String username, String code) {
        String normalized = normalizeUsername(username);
        String savedHash;
        long expiresAt;
        int attempts;
        try (Cursor cursor = getReadableDatabase().query("password_resets",
                new String[]{"code_hash", "code_expires_at", "attempts"}, "username = ?",
                new String[]{normalized}, null, null, null)) {
            if (!cursor.moveToFirst() || cursor.isNull(0)) return AuthResult.failure(AuthResult.Status.CODE_EXPIRED);
            savedHash = cursor.getString(0);
            expiresAt = cursor.getLong(1);
            attempts = cursor.getInt(2);
        }
        SQLiteDatabase db = getWritableDatabase();
        if (now() >= expiresAt) {
            db.delete("password_resets", "username = ?", new String[]{normalized});
            return AuthResult.failure(AuthResult.Status.CODE_EXPIRED);
        }
        if (attempts >= MAX_CODE_ATTEMPTS) return AuthResult.failure(AuthResult.Status.TOO_MANY_ATTEMPTS);

        if (code == null || !PasswordHasher.sameHash(savedHash, codeHash(normalized, code))) {
            db.execSQL("UPDATE password_resets SET attempts = attempts + 1 WHERE username = ?", new Object[]{normalized});
            return AuthResult.failure(attempts + 1 >= MAX_CODE_ATTEMPTS
                    ? AuthResult.Status.TOO_MANY_ATTEMPTS : AuthResult.Status.CODE_WRONG);
        }

        // Right code: it cannot be used again; hand out a short-lived token for the new-password screen
        String token = PasswordHasher.newToken();
        ContentValues values = new ContentValues();
        values.putNull("code_hash");
        values.put("reset_token_hash", PasswordHasher.sha256(token));
        values.put("token_expires_at", now() + RESET_TOKEN_MS);
        db.update("password_resets", values, "username = ?", new String[]{normalized});
        return AuthResult.success(getUser(normalized), token);
    }

    /** Removes a reset code that could not be delivered, so nobody can use it. */
    @WorkerThread public void cancelReset(String username) {
        getWritableDatabase().delete("password_resets", "username = ?", new String[]{normalizeUsername(username)});
    }

    /**
     * Sets the new password using the token from verifyResetCode, then logs the account out
     * everywhere. SUCCESS, or CODE_EXPIRED when the token is wrong, used or expired.
     */
    @WorkerThread public AuthResult resetPassword(String username, String resetToken, String newPassword) {
        if (isBlank(resetToken)) return AuthResult.failure(AuthResult.Status.CODE_EXPIRED);
        String normalized = normalizeUsername(username);
        SQLiteDatabase db = getWritableDatabase();
        db.beginTransaction();
        try {
            if (count("SELECT COUNT(*) FROM password_resets WHERE username = ? AND reset_token_hash = ? "
                    + "AND token_expires_at > ?", normalized, PasswordHasher.sha256(resetToken),
                    String.valueOf(now())) == 0) {
                return AuthResult.failure(AuthResult.Status.CODE_EXPIRED);
            }
            savePassword(db, normalized, newPassword);
            db.delete("password_resets", "username = ?", new String[]{normalized});
            db.delete("sessions", "username = ?", new String[]{normalized});
            db.setTransactionSuccessful();
        } finally {
            db.endTransaction();
        }
        return AuthResult.success(getUser(normalized));
    }

    /* ------------------------------------- Helpers ------------------------------------- */

    static String normalizeUsername(String username) {
        return username == null ? "" : username.trim().toLowerCase(Locale.ROOT);
    }

    long now() { return System.currentTimeMillis(); }

    private void savePassword(SQLiteDatabase db, String username, String newPassword) {
        String salt = PasswordHasher.newSalt();
        ContentValues values = new ContentValues();
        values.put("password_hash", PasswordHasher.hashPassword(newPassword, salt));
        values.put("password_salt", salt);
        values.put("has_password", 1);
        values.put("updated_at", now());
        db.update("users", values, "username = ?", new String[]{username});
    }

    private static String codeHash(String username, String code) {
        return PasswordHasher.sha256(normalizeUsername(username) + ":" + code.trim());
    }

    private long count(String sql, String... args) {
        try (Cursor cursor = getReadableDatabase().rawQuery(sql, args)) {
            return cursor.moveToFirst() ? cursor.getLong(0) : 0;
        }
    }

    private static User readUser(Cursor cursor) {
        User user = new User(cursor.getString(0), cursor.getString(1), cursor.getString(2), cursor.getString(3));
        user.setPhotoUri(cursor.isNull(4) ? null : cursor.getString(4));
        user.setDiscountType(cursor.getString(5));
        user.setDiscountStatus(cursor.getString(6));
        user.setDiscountIdInfo(cursor.getString(7));
        user.setRouteAlertsOn(cursor.getInt(8) == 1);
        user.setCreatedAt(cursor.getLong(9));
        user.setHasPassword(cursor.getInt(10) == 1);
        return user;
    }

    private static ContentValues profileValues(User user) {
        ContentValues values = new ContentValues();
        values.put("full_name", user.getFullName().trim());
        values.put("email", user.getEmail().trim());
        values.put("mobile", user.getMobile());
        values.put("photo_uri", user.getPhotoUri());
        values.put("discount_type", user.getDiscountType());
        values.put("discount_status", user.getDiscountStatus());
        values.put("discount_info", user.getDiscountIdInfo() == null ? "" : user.getDiscountIdInfo());
        values.put("route_alerts", user.isRouteAlertsOn() ? 1 : 0);
        return values;
    }

    private static boolean isBlank(String value) {
        return value == null || value.trim().isEmpty();
    }

    /* -------------------------------- Saved Routes -------------------------------- */

    @WorkerThread public List<RouteItem> getSavedRoutes(String username) {
        List<RouteItem> list = new ArrayList<>();
        if (isBlank(username)) return list;
        String normalized = normalizeUsername(username);
        SQLiteDatabase db = getReadableDatabase();
        try (Cursor cursor = db.query("saved_routes",
                new String[]{"route_name", "route_cost", "eta", "next_trip", "operator"},
                "username = ?", new String[]{normalized}, null, null, "id ASC")) {
            while (cursor.moveToNext()) {
                list.add(new RouteItem(
                        cursor.getString(0),
                        cursor.getString(1),
                        cursor.getString(2),
                        cursor.getString(3),
                        cursor.getString(4)
                ));
            }
        }
        return list;
    }

    @WorkerThread public void saveRoute(String username, RouteItem route) {
        if (isBlank(username) || route == null) return;
        String normalized = normalizeUsername(username);
        ContentValues values = new ContentValues();
        values.put("username", normalized);
        values.put("route_name", route.getRouteName());
        values.put("route_cost", route.getRouteCost());
        values.put("eta", route.getEta());
        values.put("next_trip", route.getNextTrip());
        values.put("operator", route.getOperator());
        getWritableDatabase().insertWithOnConflict("saved_routes", null, values, SQLiteDatabase.CONFLICT_REPLACE);
    }

    @WorkerThread public void removeSavedRoute(String username, String routeName) {
        if (isBlank(username) || isBlank(routeName)) return;
        String normalized = normalizeUsername(username);
        getWritableDatabase().delete("saved_routes", "username = ? AND route_name = ?",
                new String[]{normalized, routeName});
    }
}
