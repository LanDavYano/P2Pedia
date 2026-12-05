package com.itismob.s02.mco2.lgroup3.p2pedia;

import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import androidx.test.ext.junit.runners.AndroidJUnit4;
import androidx.test.platform.app.InstrumentationRegistry;
import org.junit.After;
import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import java.util.UUID;
import static org.junit.Assert.*;

/** Uses its own disposable database; never opens the application's user file. */
@RunWith(AndroidJUnit4.class)
public class UserDatabaseTest {
    private Context context;
    private String name;
    private UserDatabase database;

    @Before public void setup() {
        context = InstrumentationRegistry.getInstrumentation().getTargetContext();
        name = "users-test-" + UUID.randomUUID() + ".db";
        database = new UserDatabase(context, name);
    }

    @After public void cleanup() {
        database.close();
        context.deleteDatabase(name);
    }

    private User juan() {
        return new User("Juan.Dela", "Juan Dela Cruz", "juan@example.com", "9171234567");
    }

    @Test public void registerStoresHashAndRejectsDuplicates() {
        AuthResult result = database.registerUser(juan(), "password1");
        assertTrue(result.isSuccess());
        assertEquals("juan.dela", result.getUser().getUsername());
        assertTrue(result.getUser().getCreatedAt() > 0);

        assertEquals(AuthResult.Status.USERNAME_TAKEN,
                database.registerUser(new User("JUAN.dela", "Other", "other@example.com", "9170000000"), "password1").getStatus());
        assertEquals(AuthResult.Status.EMAIL_TAKEN,
                database.registerUser(new User("maria", "Maria", "JUAN@example.com", "9170000000"), "password1").getStatus());

        try (Cursor cursor = database.getReadableDatabase().rawQuery(
                "SELECT password_hash FROM users WHERE username = 'juan.dela'", null)) {
            assertTrue(cursor.moveToFirst());
            assertNotEquals("password1", cursor.getString(0));
        }
    }

    @Test public void credentialsAreCaseInsensitiveForUsernameOnly() {
        database.registerUser(juan(), "password1");
        assertNotNull(database.checkCredentials("JUAN.DELA", "password1"));
        assertNull(database.checkCredentials("juan.dela", "Password1"));
        assertNull(database.checkCredentials("nobody", "password1"));
    }

    @Test public void profileUpdatesPersistAndKeepEmailsUnique() {
        database.registerUser(juan(), "password1");
        database.registerUser(new User("maria", "Maria Clara", "maria@example.com", "9179999999"), "password1");

        User user = database.getUser("juan.dela");
        user.setFullName("Juan P. Dela Cruz");
        user.setDiscountType(UserManager.DISCOUNT_STUDENT);
        user.setDiscountStatus(UserManager.STATUS_PENDING);
        assertTrue(database.updateProfile(user).isSuccess());
        assertTrue(database.setRouteAlerts("juan.dela", false));

        database.close();
        database = new UserDatabase(context, name);
        User saved = database.getUser("juan.dela");
        assertEquals("Juan P. Dela Cruz", saved.getFullName());
        assertEquals(UserManager.STATUS_PENDING, saved.getDiscountStatus());
        assertFalse(saved.isRouteAlertsOn());

        saved.setEmail("MARIA@example.com");
        assertEquals(AuthResult.Status.EMAIL_TAKEN, database.updateProfile(saved).getStatus());
        assertEquals("juan@example.com", database.getUser("juan.dela").getEmail());
    }

    @Test public void rememberMeSessionsSurviveButOthersEndOnRestart() {
        database.registerUser(juan(), "password1");
        String remembered = database.createSession("juan.dela", true);
        String notRemembered = database.createSession("juan.dela", false);

        assertEquals("juan.dela", database.getSessionUser(notRemembered).getUsername());
        assertEquals("juan.dela", database.resumeRememberedSession(remembered).getUsername());
        assertNull(database.resumeRememberedSession(notRemembered));   // ended on app restart
        assertNull(database.getSessionUser(notRemembered));

        assertTrue(database.deleteSession(remembered));                 // log out
        assertNull(database.resumeRememberedSession(remembered));
    }

    @Test public void expiredSessionIsRejected() {
        database.registerUser(juan(), "password1");
        String token = database.createSession("juan.dela", true);
        ContentValues values = new ContentValues();
        values.put("expires_at", System.currentTimeMillis() - 1);
        database.getWritableDatabase().update("sessions", values, null, null);
        assertNull(database.getSessionUser(token));
        assertNull(database.resumeRememberedSession(token));
    }

    @Test public void passwordResetFlowWorksOnce() {
        database.registerUser(juan(), "password1");
        String session = database.createSession("juan.dela", true);

        assertEquals(AuthResult.Status.USER_NOT_FOUND,
                database.createResetCode("nobody", UserDatabase.METHOD_SMS).getStatus());
        String code = database.createResetCode("juan.dela", UserDatabase.METHOD_SMS).getValue();
        String wrong = code.equals("000000") ? "111111" : "000000";

        assertEquals(AuthResult.Status.CODE_WRONG, database.verifyResetCode("juan.dela", wrong).getStatus());
        AuthResult verified = database.verifyResetCode("juan.dela", code);
        assertTrue(verified.isSuccess());
        assertEquals(AuthResult.Status.CODE_EXPIRED, database.verifyResetCode("juan.dela", code).getStatus()); // used

        assertEquals(AuthResult.Status.CODE_EXPIRED,
                database.resetPassword("juan.dela", "not-the-token", "newpassword2").getStatus());
        assertTrue(database.resetPassword("juan.dela", verified.getValue(), "newpassword2").isSuccess());
        assertEquals(AuthResult.Status.CODE_EXPIRED,
                database.resetPassword("juan.dela", verified.getValue(), "another3").getStatus()); // one-time

        assertNull(database.checkCredentials("juan.dela", "password1"));
        assertNotNull(database.checkCredentials("juan.dela", "newpassword2"));
        assertNull(database.getSessionUser(session)); // logged out everywhere
    }

    @Test public void resetCodeLocksAfterFiveWrongTriesAndExpires() {
        database.registerUser(juan(), "password1");
        String code = database.createResetCode("juan.dela", UserDatabase.METHOD_EMAIL).getValue();
        String wrong = code.equals("000000") ? "111111" : "000000";
        for (int i = 1; i < UserDatabase.MAX_CODE_ATTEMPTS; i++) {
            assertEquals(AuthResult.Status.CODE_WRONG, database.verifyResetCode("juan.dela", wrong).getStatus());
        }
        assertEquals(AuthResult.Status.TOO_MANY_ATTEMPTS, database.verifyResetCode("juan.dela", wrong).getStatus());
        assertEquals(AuthResult.Status.TOO_MANY_ATTEMPTS, database.verifyResetCode("juan.dela", code).getStatus());

        // A new code starts over; an expired code is rejected
        String fresh = database.createResetCode("juan.dela", UserDatabase.METHOD_EMAIL).getValue();
        ContentValues values = new ContentValues();
        values.put("code_expires_at", System.currentTimeMillis() - 1);
        database.getWritableDatabase().update("password_resets", values, null, null);
        assertEquals(AuthResult.Status.CODE_EXPIRED, database.verifyResetCode("juan.dela", fresh).getStatus());
    }

    @Test public void changePasswordKeepsOnlyCurrentSession() {
        database.registerUser(juan(), "password1");
        String thisDevice = database.createSession("juan.dela", true);
        String otherDevice = database.createSession("juan.dela", true);

        assertEquals(AuthResult.Status.WRONG_OLD_PASSWORD,
                database.changePassword("juan.dela", "wrong", "newpassword2", thisDevice).getStatus());
        assertTrue(database.changePassword("juan.dela", "password1", "newpassword2", thisDevice).isSuccess());
        assertNotNull(database.getSessionUser(thisDevice));
        assertNull(database.getSessionUser(otherDevice));
        assertNotNull(database.checkCredentials("juan.dela", "newpassword2"));
    }

    @Test public void deletingUserCascadesToSessionsAndResets() {
        database.registerUser(juan(), "password1");
        String token = database.createSession("juan.dela", true);
        database.createResetCode("juan.dela", UserDatabase.METHOD_SMS);
        assertTrue(database.deleteUser("juan.dela"));
        assertNull(database.getSessionUser(token));
        try (Cursor cursor = database.getReadableDatabase().rawQuery("SELECT COUNT(*) FROM password_resets", null)) {
            assertTrue(cursor.moveToFirst());
            assertEquals(0, cursor.getInt(0));
        }
    }

    @Test public void upgradeFromVersion1KeepsAccounts() {   // runs onUpgrade 1 -> 4
        // A phone that ran the SCRUM-10 build has only the users table (version 1)
        database.close();
        context.deleteDatabase(name);
        context.getDatabasePath(name).getParentFile().mkdirs();
        SQLiteDatabase old = SQLiteDatabase.openOrCreateDatabase(context.getDatabasePath(name), null);
        old.execSQL("CREATE TABLE users (username TEXT PRIMARY KEY NOT NULL, full_name TEXT NOT NULL, "
                + "email TEXT NOT NULL UNIQUE COLLATE NOCASE, mobile TEXT NOT NULL, password_hash TEXT NOT NULL, "
                + "password_salt TEXT NOT NULL, photo_uri TEXT, discount_type TEXT NOT NULL DEFAULT 'none', "
                + "discount_status TEXT NOT NULL DEFAULT 'none', discount_info TEXT NOT NULL DEFAULT '', "
                + "route_alerts INTEGER NOT NULL DEFAULT 1, created_at INTEGER NOT NULL, updated_at INTEGER NOT NULL)");
        String salt = PasswordHasher.newSalt();
        old.execSQL("INSERT INTO users (username, full_name, email, mobile, password_hash, password_salt, created_at, updated_at) "
                + "VALUES ('juan.dela', 'Juan Dela Cruz', 'juan@example.com', '9171234567', ?, ?, 1, 1)",
                new Object[]{PasswordHasher.hashPassword("password1", salt), salt});
        old.setVersion(1);
        old.close();

        database = new UserDatabase(context, name);   // runs onUpgrade(1 -> 2)
        assertNotNull(database.checkCredentials("juan.dela", "password1"));
        String token = database.createSession("juan.dela", true);
        assertEquals("juan.dela", database.resumeRememberedSession(token).getUsername());
        assertTrue(database.createResetCode("juan.dela", UserDatabase.METHOD_SMS).isSuccess());
        assertEquals("juan.dela", database.findGoogleUser("google-uid-1", "juan@example.com").getUser().getUsername());
        assertTrue(database.getUser("juan.dela").hasPassword());   // upgraded accounts keep their password
    }

    @Test public void undeliveredEmailCodeIsCancelled() {
        database.registerUser(juan(), "password1");
        String code = database.createResetCode("juan.dela", UserDatabase.METHOD_EMAIL).getValue();
        database.cancelReset("juan.dela");   // EmailJS could not send it
        assertEquals(AuthResult.Status.CODE_EXPIRED, database.verifyResetCode("juan.dela", code).getStatus());
    }

    @Test public void googleLoginLinksExistingAccountByEmail() {
        database.registerUser(juan(), "password1");   // juan@example.com
        AuthResult first = database.findGoogleUser("google-uid-1", "JUAN@example.com");
        assertTrue(first.isSuccess());
        assertEquals("juan.dela", first.getUser().getUsername());
        // Linked now: found by Google ID even if the email in P2Pedia changes later
        User user = database.getUser("juan.dela");
        user.setEmail("juan.new@example.com");
        assertTrue(database.updateProfile(user).isSuccess());
        assertEquals("juan.dela", database.findGoogleUser("google-uid-1", "juan@example.com").getUser().getUsername());
        assertNotNull(database.checkCredentials("juan.dela", "password1"));   // the password still works too
    }

    @Test public void newGoogleUserGetsAutomaticUsernameAndNoPassword() {
        assertEquals(AuthResult.Status.USER_NOT_FOUND,
                database.findGoogleUser("google-uid-2", "maria@example.com").getStatus());

        // The username typed on the screen is ignored: it is made from the email
        User maria = new User("", "Maria Clara", "maria@example.com", "9179999999");
        AuthResult created = database.registerGoogleUser(maria, "google-uid-2");
        assertTrue(created.isSuccess());
        assertEquals("maria", created.getUser().getUsername());
        assertFalse(created.getUser().hasPassword());
        assertEquals("maria", database.findGoogleUser("google-uid-2", null).getUser().getUsername());

        // Another "maria@..." gets the next free username
        User other = new User("", "Maria Other", "maria@other.com", "9178888888");
        assertEquals("maria2", database.registerGoogleUser(other, "google-uid-3").getUser().getUsername());

        // The same Google account cannot get a second P2Pedia account, and nothing is left behind
        User again = new User("", "Maria Clara", "maria.c@example.com", "9177777777");
        assertEquals(AuthResult.Status.EMAIL_TAKEN, database.registerGoogleUser(again, "google-uid-2").getStatus());
        assertNull(database.getUser("maria.c@example.com"));
    }

    @Test public void googleUserSetsPasswordWithoutOldOneThenLogsInWithEmail() {
        database.registerGoogleUser(new User("", "Maria Clara", "maria@example.com", "9179999999"), "google-uid-2");
        assertNull(database.checkCredentials("maria", ""));            // no password yet

        // "Set a password": the old password is not needed the first time
        assertTrue(database.changePassword("maria", "", "newpassword2", null).isSuccess());
        assertTrue(database.getUser("maria").hasPassword());
        assertNotNull(database.checkCredentials("MARIA@example.com", "newpassword2"));  // email works
        assertNotNull(database.checkCredentials("maria", "newpassword2"));              // username works

        // From now on, changing it needs the old password again
        assertEquals(AuthResult.Status.WRONG_OLD_PASSWORD,
                database.changePassword("maria", "", "another3", null).getStatus());
    }

    @Test public void normalAccountsCanLogInWithEmailToo() {
        database.registerUser(juan(), "password1");
        assertTrue(database.getUser("juan.dela").hasPassword());
        assertEquals("juan.dela", database.checkCredentials("Juan@Example.com", "password1").getUsername());
        assertNull(database.checkCredentials("juan@example.com", "wrong"));
        assertNull(database.checkCredentials("nobody@example.com", "password1"));
        assertEquals("juan.dela", database.getUser("juan@example.com").getUsername()); // Forgot password by email
        assertTrue(database.createResetCode("juan@example.com", UserDatabase.METHOD_EMAIL).isSuccess());
    }

    @Test public void accountLinkedToOneGoogleAccountIsNotTakenByAnother() {
        database.registerUser(juan(), "password1");
        assertTrue(database.findGoogleUser("google-uid-1", "juan@example.com").isSuccess());
        assertEquals(AuthResult.Status.USER_NOT_FOUND,
                database.findGoogleUser("google-uid-other", "juan@example.com").getStatus());
    }
}
