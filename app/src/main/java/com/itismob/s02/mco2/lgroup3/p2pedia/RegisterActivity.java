package com.itismob.s02.mco2.lgroup3.p2pedia;

import android.app.Activity;
import android.content.Intent;
import android.os.Bundle;
import android.widget.ImageButton;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AppCompatActivity;

import com.google.android.material.button.MaterialButton;
import com.google.android.material.checkbox.MaterialCheckBox;
import com.google.android.material.textfield.TextInputEditText;
import com.google.android.material.textfield.TextInputLayout;

/*
 * Register screen. Saves the account in UserDatabase, then returns the new username to LoginActivity.
 */
public class RegisterActivity extends AppCompatActivity {

    private TextInputLayout tilFullName, tilUsername, tilEmail, tilMobile, tilPassword, tilConfirmPassword;
    private TextInputEditText etFullName, etUsername, etEmail, etMobile, etPassword, etConfirmPassword;
    private MaterialCheckBox cbTerms;
    private MaterialButton btnCreateAccount;
    private ImageButton btnBack;
    private TextView tvLogin;

    private UserManager userManager;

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
        this.cbTerms = findViewById(R.id.cbTerms);
        this.btnCreateAccount = findViewById(R.id.btnCreateAccount);
        this.btnBack = findViewById(R.id.btnBack);
        this.tvLogin = findViewById(R.id.tvLogin);

        FormUtils.clearErrorOnType(tilFullName, tilUsername, tilEmail, tilMobile, tilPassword, tilConfirmPassword);

        btnCreateAccount.setOnClickListener(v -> attemptRegister());
        btnBack.setOnClickListener(v -> finish());
        tvLogin.setOnClickListener(v -> finish());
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

        if (!UserManager.isValidPassword(password)) {
            tilPassword.setError(getString(R.string.error_password_rules));
            valid = false;
        }

        if (!confirm.equals(password)) {
            tilConfirmPassword.setError(getString(R.string.error_password_mismatch));
            valid = false;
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
        userManager.register(user, password, result -> {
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

            Toast.makeText(this, R.string.register_success, Toast.LENGTH_SHORT).show();

            // Send the username back to LoginActivity so it is already filled in
            Intent data = new Intent();
            data.putExtra(LoginActivity.USERNAME_KEY, result.getUser().getUsername());
            setResult(Activity.RESULT_OK, data);
            finish();
        });
    }
}
