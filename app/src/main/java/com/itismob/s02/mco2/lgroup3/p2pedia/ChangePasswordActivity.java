package com.itismob.s02.mco2.lgroup3.p2pedia;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.ImageButton;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AppCompatActivity;

import com.google.android.material.button.MaterialButton;
import com.google.android.material.textfield.TextInputEditText;
import com.google.android.material.textfield.TextInputLayout;

/*
 * Change password (Profile > Account > Change password).
 * The old password is checked in UserDatabase; other devices are logged out, this one stays.
 * A Google sign-up that has no password yet sees "Set a password" instead (no old password field);
 * after that it can also log in with its email or username and this password.
 */
public class ChangePasswordActivity extends AppCompatActivity {

    private TextInputLayout tilOldPassword, tilNewPassword, tilConfirmNewPassword;
    private TextInputEditText etOldPassword, etNewPassword, etConfirmNewPassword;
    private TextView tvForgotOldPassword, tvChangePasswordTitle, tvChangePasswordSubtitle, tvOldPasswordLabel;
    private MaterialButton btnUpdatePassword;
    private ImageButton btnBack;

    private UserManager userManager;
    private User user;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_change_password);
        FormUtils.applyWindowInsets(findViewById(R.id.main));

        this.userManager = new UserManager(this);

        // Instantiate the views
        this.tilOldPassword = findViewById(R.id.tilOldPassword);
        this.tilNewPassword = findViewById(R.id.tilNewPassword);
        this.tilConfirmNewPassword = findViewById(R.id.tilConfirmNewPassword);
        this.etOldPassword = findViewById(R.id.etOldPassword);
        this.etNewPassword = findViewById(R.id.etNewPassword);
        this.etConfirmNewPassword = findViewById(R.id.etConfirmNewPassword);
        this.tvForgotOldPassword = findViewById(R.id.tvForgotOldPassword);
        this.tvChangePasswordTitle = findViewById(R.id.tvChangePasswordTitle);
        this.tvChangePasswordSubtitle = findViewById(R.id.tvChangePasswordSubtitle);
        this.tvOldPasswordLabel = findViewById(R.id.tvOldPasswordLabel);
        this.btnUpdatePassword = findViewById(R.id.btnUpdatePassword);
        this.btnBack = findViewById(R.id.btnBack);

        FormUtils.clearErrorOnType(tilOldPassword, tilNewPassword, tilConfirmNewPassword);

        btnUpdatePassword.setOnClickListener(v -> updatePassword());
        btnBack.setOnClickListener(v -> finish());
        tvForgotOldPassword.setOnClickListener(v -> {
            if (user == null) {
                return;
            }
            Intent intent = new Intent(ChangePasswordActivity.this, ForgotPasswordActivity.class);
            intent.putExtra(LoginActivity.USERNAME_KEY, user.getUsername());
            startActivity(intent);
        });

        // Load the logged-in user from the database
        btnUpdatePassword.setEnabled(false);
        userManager.getLoggedInUser(loggedIn -> {
            if (isFinishing() || isDestroyed()) {
                return;
            }
            if (loggedIn == null) {
                finish(); // session ended; the Profile tab sends the user to Log in
                return;
            }
            this.user = loggedIn;
            if (!user.hasPassword()) {
                showSetPasswordMode();
            }
            btnUpdatePassword.setEnabled(true);
        });
    }

    // Google sign-up without a password: no old password to type
    private void showSetPasswordMode() {
        tvChangePasswordTitle.setText(R.string.set_password_title);
        tvChangePasswordSubtitle.setText(R.string.set_password_subtitle);
        btnUpdatePassword.setText(R.string.set_password_button);
        tvOldPasswordLabel.setVisibility(View.GONE);
        tilOldPassword.setVisibility(View.GONE);
        tvForgotOldPassword.setVisibility(View.GONE);
        etNewPassword.requestFocus();
    }

    private void updatePassword() {
        if (user == null) {
            return;
        }
        String oldPassword = etOldPassword.getText() == null ? "" : etOldPassword.getText().toString();
        String newPassword = etNewPassword.getText() == null ? "" : etNewPassword.getText().toString();
        String confirm = etConfirmNewPassword.getText() == null ? "" : etConfirmNewPassword.getText().toString();

        boolean valid = true;
        if (user.hasPassword() && oldPassword.isEmpty()) {
            tilOldPassword.setError(getString(R.string.error_required));
            valid = false;
        }
        if (!UserManager.isValidPassword(newPassword)) {
            tilNewPassword.setError(getString(R.string.error_password_rules));
            valid = false;
        }
        if (!confirm.equals(newPassword)) {
            tilConfirmNewPassword.setError(getString(R.string.error_password_mismatch));
            valid = false;
        }
        if (!valid) {
            return;
        }

        btnUpdatePassword.setEnabled(false);
        userManager.changePassword(user.getUsername(), oldPassword, newPassword, result -> {
            if (isFinishing() || isDestroyed()) {
                return;
            }
            btnUpdatePassword.setEnabled(true);

            if (result.getStatus() == AuthResult.Status.WRONG_OLD_PASSWORD) {
                tilOldPassword.setError(getString(R.string.error_old_password));
                return;
            }
            if (!result.isSuccess()) {
                Toast.makeText(this, R.string.error_generic, Toast.LENGTH_SHORT).show();
                return;
            }
            Toast.makeText(this, user.hasPassword() ? R.string.change_password_done : R.string.set_password_done,
                    Toast.LENGTH_LONG).show();
            finish();
        });
    }
}
