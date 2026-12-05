package com.itismob.s02.mco2.lgroup3.p2pedia;

import android.content.Intent;
import android.os.Bundle;
import android.widget.ImageButton;
import android.widget.Toast;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AppCompatActivity;

import com.google.android.material.button.MaterialButton;
import com.google.android.material.textfield.TextInputEditText;
import com.google.android.material.textfield.TextInputLayout;

/*
 * Set a new password after the reset code was verified. Then the user logs in again.
 */
public class NewPasswordActivity extends AppCompatActivity {

    private TextInputLayout tilNewPassword, tilConfirmNewPassword;
    private TextInputEditText etNewPassword, etConfirmNewPassword;
    private MaterialButton btnSavePassword;
    private ImageButton btnBack;

    private UserManager userManager;
    private String username;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_new_password);
        FormUtils.applyWindowInsets(findViewById(R.id.main));

        this.userManager = new UserManager(this);
        this.username = getIntent().getStringExtra(LoginActivity.USERNAME_KEY);

        // Instantiate the views
        this.tilNewPassword = findViewById(R.id.tilNewPassword);
        this.tilConfirmNewPassword = findViewById(R.id.tilConfirmNewPassword);
        this.etNewPassword = findViewById(R.id.etNewPassword);
        this.etConfirmNewPassword = findViewById(R.id.etConfirmNewPassword);
        this.btnSavePassword = findViewById(R.id.btnSavePassword);
        this.btnBack = findViewById(R.id.btnBack);

        FormUtils.clearErrorOnType(tilNewPassword, tilConfirmNewPassword);

        btnSavePassword.setOnClickListener(v -> savePassword());
        btnBack.setOnClickListener(v -> finish());
    }

    private void savePassword() {
        String password = etNewPassword.getText() == null ? "" : etNewPassword.getText().toString();
        String confirm = etConfirmNewPassword.getText() == null ? "" : etConfirmNewPassword.getText().toString();

        boolean valid = true;
        if (!UserManager.isValidPassword(password)) {
            tilNewPassword.setError(getString(R.string.error_password_rules));
            valid = false;
        }
        if (!confirm.equals(password)) {
            tilConfirmNewPassword.setError(getString(R.string.error_password_mismatch));
            valid = false;
        }
        if (!valid) {
            return;
        }

        // Save the new password in UserDatabase
        btnSavePassword.setEnabled(false);
        userManager.setPassword(username, password, result -> {
            if (isFinishing() || isDestroyed()) {
                return;
            }
            btnSavePassword.setEnabled(true);
            if (!result.isSuccess()) {
                Toast.makeText(this, R.string.error_generic, Toast.LENGTH_SHORT).show();
                return;
            }

            userManager.logout(); // log in again with the new password
            Toast.makeText(this, R.string.new_password_saved, Toast.LENGTH_LONG).show();

            // Start a fresh Log in screen with the username filled in
            Intent intent = new Intent(this, LoginActivity.class);
            intent.putExtra(LoginActivity.USERNAME_KEY, username);
            intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
            startActivity(intent);
            finish();
        });
    }
}
