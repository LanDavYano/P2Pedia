package com.itismob.s02.mco2.lgroup3.p2pedia;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.security.spec.InvalidKeySpecException;
import java.util.Locale;

import javax.crypto.SecretKeyFactory;
import javax.crypto.spec.PBEKeySpec;

/**
 * Hashing for the user database. Passwords are never stored: only a salted PBKDF2 hash.
 * Session tokens and reset codes are stored as SHA-256 hashes, so a copied database file
 * cannot be used to log in. PBKDF2 is slow on purpose: call it on a background thread.
 */
public final class PasswordHasher {
    // PBKDF2WithHmacSHA1 is the PBKDF2 variant available on every Android version from API 24
    private static final String ALGORITHM = "PBKDF2WithHmacSHA1";
    static final int ITERATIONS = 25_000;
    private static final int KEY_LENGTH_BITS = 256;
    private static final SecureRandom RANDOM = new SecureRandom();

    private PasswordHasher() { }

    /** A new random salt for one account, as hex. */
    public static String newSalt() { return randomHex(16); }

    /** A new random session / reset token, as hex. */
    public static String newToken() { return randomHex(32); }

    /** A new random 6-digit code such as "042917". */
    public static String newCode() { return String.format(Locale.ROOT, "%06d", RANDOM.nextInt(1_000_000)); }

    public static String hashPassword(String password, String saltHex) {
        PBEKeySpec spec = new PBEKeySpec(password.toCharArray(), fromHex(saltHex), ITERATIONS, KEY_LENGTH_BITS);
        try {
            return toHex(SecretKeyFactory.getInstance(ALGORITHM).generateSecret(spec).getEncoded());
        } catch (NoSuchAlgorithmException | InvalidKeySpecException e) {
            throw new IllegalStateException(e);
        } finally {
            spec.clearPassword();
        }
    }

    /** Compares in constant time so the check does not leak how many characters matched. */
    public static boolean matches(String password, String saltHex, String expectedHashHex) {
        // An empty password never matches (Android's PBKDF2 also refuses to hash an empty password)
        if (password == null || password.isEmpty() || saltHex == null || expectedHashHex == null) return false;
        return MessageDigest.isEqual(fromHex(hashPassword(password, saltHex)), fromHex(expectedHashHex));
    }

    public static String sha256(String text) {
        try {
            return toHex(MessageDigest.getInstance("SHA-256").digest(text.getBytes(StandardCharsets.UTF_8)));
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException(e);
        }
    }

    /** Constant-time comparison of two hex hashes. */
    public static boolean sameHash(String a, String b) {
        if (a == null || b == null) return false;
        return MessageDigest.isEqual(a.getBytes(StandardCharsets.US_ASCII), b.getBytes(StandardCharsets.US_ASCII));
    }

    private static String randomHex(int byteCount) {
        byte[] bytes = new byte[byteCount];
        RANDOM.nextBytes(bytes);
        return toHex(bytes);
    }

    private static String toHex(byte[] bytes) {
        StringBuilder hex = new StringBuilder(bytes.length * 2);
        for (byte b : bytes) hex.append(String.format(Locale.ROOT, "%02x", b));
        return hex.toString();
    }

    private static byte[] fromHex(String hex) {
        if (hex.length() % 2 != 0) throw new IllegalArgumentException("Invalid hex");
        byte[] bytes = new byte[hex.length() / 2];
        for (int i = 0; i < bytes.length; i++) {
            bytes[i] = (byte) Integer.parseInt(hex.substring(i * 2, i * 2 + 2), 16);
        }
        return bytes;
    }
}