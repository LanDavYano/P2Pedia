package com.itismob.s02.mco2.lgroup3.p2pedia;

import android.app.Activity;
import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.ImageButton;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AppCompatActivity;

import com.google.android.material.button.MaterialButton;
import com.google.android.material.checkbox.MaterialCheckBox;
import com.google.android.material.textfield.TextInputEditText;
import com.google.android.material.textfield.TextInputLayout;

import java.util.Locale;

/*
 * Register screen. Saves the account in UserDatabase, then returns the new username to LoginActivity.
 *
 * Google mode ("Finish signing up"): opened by LoginActivity the first time someone continues with
 * Google. Name and email come from Google; the user picks a username and adds a mobile number
 * (no password needed). The account is linked to Google and the user goes straight to the app.
 */
public class RegisterActivity extends AppCompatActivity {

    // Extras for Google mode (sent by LoginActivity)
    public static final String GOOGLE_UID_KEY = "GOOGLE_UID_KEY";
    public static final String GOOGLE_EMAIL_KEY = "GOOGLE_EMAIL_KEY";
    public static final String GOOGLE_NAME_KEY = "GOOGLE_NAME_KEY";
    public static final String REMEMBER_ME_KEY = "REMEMBER_ME_KEY";

    private TextInputLayout tilFullName, tilUsername, tilEmail, tilMobile, tilPassword, tilConfirmPassword;
    private TextInputEditText etFullName, etUsername, etEmail, etMobile, etPassword, etConfirmPassword;
    private TextView tvRegisterTitle, tvRegisterSubtitle, tvPasswordLabel, tvConfirmPasswordLabel;
    private MaterialCheckBox cbTerms;
    private MaterialButton btnCreateAccount;
    private ImageButton btnBack;
    private TextView tvLogin;

    private UserManager userManager;
    private String googleUid;       // null = normal register; set = finishing a Google sign-up
    private boolean rememberMe;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_register);
        FormUtils.applyWindowInsets(findViewById(R.id.main));

        this.userManager = new UserManager(this);

        // Instantiate the views
        this.tilFullName = findViewById(R.id.tilFullName);
        this.tilUsername = findViewById(R.id.tilUsername);
        this.tilEmail = findViewById(R.id.tilEmail);
        this.tilMobile = findViewById(R.id.tilMobile);
        this.tilPassword = findViewById(R.id.tilPassword);
        this.tilConfirmPassword = findViewById(R.id.tilConfirmPassword);
        this.etFullName = findViewById(R.id.etFullName);
        this.etUsername = findViewById(R.id.etUsername);
        this.etEmail = findViewById(R.id.etEmail);
        this.etMobile = findViewById(R.id.etMobile);
        this.etPassword = findViewById(R.id.etPassword);
        this.etConfirmPassword = findViewById(R.id.etConfirmPassword);
        this.tvRegisterTitle = findViewById(R.id.tvRegisterTitle);
        this.tvRegisterSubtitle = findViewById(R.id.tvRegisterSubtitle);
        this.tvPasswordLabel = findViewById(R.id.tvPasswordLabel);
        this.tvConfirmPasswordLabel = findViewById(R.id.tvConfirmPasswordLabel);
        this.cbTerms = findViewById(R.id.cbTerms);
        this.btnCreateAccount = findViewById(R.id.btnCreateAccount);
        this.btnBack = findViewById(R.id.btnBack);
        this.tvLogin = findViewById(R.id.tvLogin);

        FormUtils.clearErrorOnType(tilFullName, tilUsername, tilEmail, tilMobile, tilPassword, tilConfirmPassword);

        // Data from LoginActivity when continuing with Google
        Intent intent = getIntent();
        this.googleUid = intent.getStringExtra(GOOGLE_UID_KEY);
        this.rememberMe = intent.getBooleanExtra(REMEMBER_ME_KEY, true);
        if (isGoogleMode() && savedInstanceState == null) {
            showGoogleMode(intent.getStringExtra(GOOGLE_NAME_KEY), intent.getStringExtra(GOOGLE_EMAIL_KEY));
        } else if (isGoogleMode()) {
            hidePasswordFields(); // screen rotated: the typed text is restored by Android
        }

        btnCreateAccount.setOnClickListener(v -> attemptRegister());
        btnBack.setOnClickListener(v -> finish());
        tvLogin.setOnClickListener(v -> finish());
    }

    private boolean isGoogleMode() {
        return googleUid != null;
    }

    // "Finish signing up": fill in what Google gave us and hide the password fields
    private void showGoogleMode(String googleName, String googleEmail) {
        tvRegisterTitle.setText(R.string.register_google_title);
        tvRegisterSubtitle.setText(R.string.register_google_subtitle);
        btnCreateAccount.setText(R.string.register_google_button);

        etFullName.setText(googleName);
        etEmail.setText(googleEmail);
        etUsername.setText(suggestUsername(googleEmail));
        hidePasswordFields();
        etMobile.requestFocus();
    }

    private void hidePasswordFields() {
        etEmail.setEnabled(false); // it must stay the Google account's email
        tvPasswordLabel.setVisibility(View.GONE);
        tilPassword.setVisibility(View.GONE);
        tvConfirmPasswordLabel.setVisibility(View.GONE);
        tilConfirmPassword.setVisibility(View.GONE);
    }

    // "Juan.Dela-Cruz99@gmail.com" -> "juan.delacruz99" (4-20 letters, numbers, dots or underscores)
    private static String suggestUsername(String email) {
        String name = email == null ? "" : email;
        int at = name.indexOf('@');
        if (at > 0) {
            name = name.substring(0, at);
        }
        name = name.toLowerCase(Locale.ROOT).replaceAll("[^a-z0-9._]", "");
        if (name.length() > 20) {
            name = name.substring(0, 20);
        }
        while (name.length() < 4) {
            name = name + "0";
        }
        return name;
    }

    private void attemptRegister() {
        String fullName = FormUtils.text(etFullName);
        String username = FormUtils.text(etUsername);
        String email = FormUtils.text(etEmail);
        String mobile = FormUtils.text(etMobile).replace(" ", "");
        String password = etPassword.getText() == null ? "" : etPassword.getText().toString();
        String confirm = etConfirmPassword.getText() == null ? "" : etConfirmPassword.getText().toString();

        boolean valid = true;

        if (fullName.isEmpty()) {
            tilFullName.setError(getString(R.string.error_required));
            valid = false;
        }

        if (username.isEmpty()) {
            tilUsername.setError(getString(R.string.error_required));
            valid = false;
        } else if (!UserManager.isValidUsername(username)) {
            tilUsername.setError(getString(R.string.error_username_format));
            valid = false;
        }

        if (email.isEmpty()) {
            tilEmail.setError(getString(R.string.error_required));
            valid = false;
        } else if (!UserManager.isValidEmail(email)) {
            tilEmail.setError(getString(R.string.error_email_format));
            valid = false;
        }

        if (mobile.isEmpty()) {
            tilMobile.setError(getString(R.string.error_required));
            valid = false;
        } else if (!UserManager.isValidMobile(mobile)) {
            tilMobile.setError(getString(R.string.error_mobile_format));
            valid = false;
        }

        // Google accounts log in with Google, so they don't need a password here
        if (!isGoogleMode()) {
            if (!UserManager.isValidPassword(password)) {
                tilPassword.setError(getString(R.string.error_password_rules));
                valid = false;
            }
            if (!confirm.equals(password)) {
                tilConfirmPassword.setError(getString(R.string.error_password_mismatch));
                valid = false;
            }
        }

        if (!valid) {
            return;
        }

        if (!cbTerms.isChecked()) {
            Toast.makeText(this, R.string.error_terms, Toast.LENGTH_SHORT).show();
            return;
        }

        // Save the account (the database also rejects a username or email that is already used)
        User user = new User(username, fullName, email, mobile);
        btnCreateAccount.setEnabled(false);
        UserManager.ResultCallback callback = result -> {
            if (isFinishing() || isDestroyed()) {
                return;
            }
            btnCreateAccount.setEnabled(true);

            if (result.getStatus() == AuthResult.Status.USERNAME_TAKEN) {
                tilUsername.setError(getString(R.string.error_username_taken));
                return;
            }
            if (result.getStatus() == AuthResult.Status.EMAIL_TAKEN) {
                tilEmail.setError(getString(R.string.error_email_taken));
                return;
            }
            if (!result.isSuccess()) {
                Toast.makeText(this, R.string.error_generic, Toast.LENGTH_SHORT).show();
                return;
            }

            if (isGoogleMode()) {
                // Signed up and logged in with Google: go straight to the app
                Intent main = new Intent(this, MainActivity.class);
                main.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
                startActivity(main);
                finish();
                return;
            }

            Toast.makeText(this, R.string.register_success, Toast.LENGTH_SHORT).show();

            // Send the username back to LoginActivity so it is already filled in
            Intent data = new Intent();
            data.putExtra(LoginActivity.USERNAME_KEY, result.getUser().getUsername());
            setResult(Activity.RESULT_OK, data);
            finish();
        };

        if (isGoogleMode()) {
            userManager.registerWithGoogle(user, googleUid, rememberMe, callback);
        } else {
            userManager.register(user, password, callback);
        }
    }
}
