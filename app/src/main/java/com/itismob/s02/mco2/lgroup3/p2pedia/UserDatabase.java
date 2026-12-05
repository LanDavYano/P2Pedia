package com.itismob.s02.mco2.lgroup3.p2pedia;

import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteConstraintException;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteOpenHelper;
import androidx.annotation.WorkerThread;
import java.util.Locale;

/**
 * Local user/account storage. Same approach as DirectoryDatabase: call database methods on a
 * background executor (UserManager does this). Uses its own file, separate from the
 * terminal/agency directory.
 *
 * Passwords are stored only as salted PBKDF2 hashes (see PasswordHasher). Usernames are
 * stored in lowercase.
 */
public final class UserDatabase extends SQLiteOpenHelper {
    private static final String DATABASE_NAME = "p2pedia_users.db";
    private static final int DATABASE_VERSION = 1;
    private static volatile UserDatabase instance;

    private static final String[] USER_COLUMNS = {"username", "full_name", "email", "mobile", "photo_uri",
            "discount_type", "discount_status", "discount_info", "route_alerts", "created_at"};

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
        // Lets later tables reference users(username) with ON DELETE CASCADE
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
                + "created_at INTEGER NOT NULL, updated_at INTEGER NOT NULL)");
    }

    @Override public void onUpgrade(SQLiteDatabase db, int oldVersion, int newVersion) {
        // Add explicit ALTER TABLE/data migrations when raising DATABASE_VERSION.
        // Fail safely instead of dropping tables and losing registered accounts.
        throw new IllegalStateException("Missing user database migration from " + oldVersion + " to " + newVersion);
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

    /** Returns null when the username is absent. */
    @WorkerThread public User getUser(String username) {
        if (isBlank(username)) return null;
        try (Cursor cursor = getReadableDatabase().query("users", USER_COLUMNS, "username = ?",
                new String[]{normalizeUsername(username)}, null, null, null)) {
            return cursor.moveToFirst() ? readUser(cursor) : null;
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

    @WorkerThread public boolean deleteUser(String username) {
        return getWritableDatabase().delete("users", "username = ?", new String[]{normalizeUsername(username)}) == 1;
    }

    /** The user when the username and password match, otherwise null. */
    @WorkerThread public User checkCredentials(String username, String password) {
        if (isBlank(username) || password == null) return null;
        try (Cursor cursor = getReadableDatabase().query("users", new String[]{"password_hash", "password_salt"},
                "username = ?", new String[]{normalizeUsername(username)}, null, null, null)) {
            if (!cursor.moveToFirst() || !PasswordHasher.matches(password, cursor.getString(1), cursor.getString(0))) {
                return null;
            }
        }
        return getUser(username);
    }

    /** SUCCESS, or WRONG_OLD_PASSWORD. */
    @WorkerThread public AuthResult changePassword(String username, String oldPassword, String newPassword) {
        if (checkCredentials(username, oldPassword) == null) {
            return AuthResult.failure(AuthResult.Status.WRONG_OLD_PASSWORD);
        }
        return setPassword(username, newPassword);
    }

    /** Sets a new password without the old one (used after the reset code). SUCCESS or USER_NOT_FOUND. */
    @WorkerThread public AuthResult setPassword(String username, String newPassword) {
        String normalized = normalizeUsername(username);
        String salt = PasswordHasher.newSalt();
        ContentValues values = new ContentValues();
        values.put("password_hash", PasswordHasher.hashPassword(newPassword, salt));
        values.put("password_salt", salt);
        values.put("updated_at", now());
        if (getWritableDatabase().update("users", values, "username = ?", new String[]{normalized}) != 1) {
            return AuthResult.failure(AuthResult.Status.USER_NOT_FOUND);
        }
        return AuthResult.success(getUser(normalized));
    }

    /* ------------------------------------- Helpers ------------------------------------- */

    static String normalizeUsername(String username) {
        return username == null ? "" : username.trim().toLowerCase(Locale.ROOT);
    }

    long now() { return System.currentTimeMillis(); }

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
}
