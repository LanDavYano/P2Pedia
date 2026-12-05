package com.itismob.s02.mco2.lgroup3.p2pedia;

import org.junit.Test;
import static org.junit.Assert.*;

/** Plain JVM test (no device needed): ./gradlew test */
public class PasswordHasherTest {

    @Test public void samePasswordMatchesOnlyWithItsOwnSalt() {
        String salt = PasswordHasher.newSalt();
        String hash = PasswordHasher.hashPassword("password1", salt);
        assertTrue(PasswordHasher.matches("password1", salt, hash));
        assertFalse(PasswordHasher.matches("Password1", salt, hash));
        assertFalse(PasswordHasher.matches("password1", PasswordHasher.newSalt(), hash));
        assertNotEquals(hash, PasswordHasher.hashPassword("password1", PasswordHasher.newSalt()));
    }

    @Test public void codesAndTokensHaveTheRightShape() {
        assertTrue(PasswordHasher.newCode().matches("\\d{6}"));
        assertEquals(64, PasswordHasher.newToken().length());
        assertNotEquals(PasswordHasher.newToken(), PasswordHasher.newToken());
        assertEquals(64, PasswordHasher.sha256("abc").length());
        assertTrue(PasswordHasher.sameHash(PasswordHasher.sha256("abc"), PasswordHasher.sha256("abc")));
        assertFalse(PasswordHasher.sameHash(PasswordHasher.sha256("abc"), PasswordHasher.sha256("abd")));
    }
}
