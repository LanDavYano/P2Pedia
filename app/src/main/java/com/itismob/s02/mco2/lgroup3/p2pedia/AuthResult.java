package com.itismob.s02.mco2.lgroup3.p2pedia;

/**
 * What a UserManager / UserDatabase account call returned: a status, plus the user and,
 * for password reset, the one-time reset token it produced.
 */
public final class AuthResult {

    public enum Status {
        SUCCESS,
        INVALID_CREDENTIALS,    // wrong username or password
        USERNAME_TAKEN,
        EMAIL_TAKEN,
        USER_NOT_FOUND,
        WRONG_OLD_PASSWORD,     // Change password: current password is wrong
        CODE_WRONG,             // reset code does not match
        CODE_EXPIRED,           // reset code / reset token expired, used, or never requested
        TOO_MANY_ATTEMPTS,      // 5 wrong reset codes in a row
        SEND_FAILED,            // the reset email could not be sent (no internet, EmailJS not set up)
        ERROR                   // database problem
    }

    private final Status status;
    private final User user;
    private final String value;

    private AuthResult(Status status, User user, String value) {
        this.status = status;
        this.user = user;
        this.value = value;
    }

    public static AuthResult success(User user) { return new AuthResult(Status.SUCCESS, user, null); }
    public static AuthResult success(User user, String value) { return new AuthResult(Status.SUCCESS, user, value); }
    public static AuthResult failure(Status status) { return new AuthResult(status, null, null); }

    public boolean isSuccess() { return status == Status.SUCCESS; }
    public Status getStatus() { return status; }
    public User getUser() { return user; }

    /** The one-time reset token (verifyResetCode); inside UserDatabase also the 6-digit code; null otherwise. */
    public String getValue() { return value; }
}
