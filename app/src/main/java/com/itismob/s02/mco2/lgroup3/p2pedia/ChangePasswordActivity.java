package com.itismob.s02.mco2.lgroup3.p2pedia;

import android.content.Intent;
import android.os.Bundle;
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
 */
public class ChangePasswordActivity extends AppCompatActivity {

    private TextInputLayout tilOldPassword, tilNewPassword, tilConfirmNewPassword;
    private TextInputEditText etOldPassword, etNewPassword, etConfirmNewPassword;
    private TextView tvForgotOldPassword;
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
        this.user = userManager.getLoggedInUser();
        if (user == null) {
            finish();
            return;
        }

        // Instantiate the views
        this.tilOldPassword = findViewById(R.id.tilOldPassword);
        this.tilNewPassword = findViewById(R.id.tilNewPassword);
        this.tilConfirmNewPassword = findViewById(R.id.tilConfirmNewPassword);
        this.etOldPassword = findViewById(R.id.etOldPassword);
        this.etNewPassword = findViewById(R.id.etNewPassword);
        this.etConfirmNewPassword = findViewById(R.id.etConfirmNewPassword);
        this.tvForgotOldPassword = findViewById(R.id.tvForgotOldPassword);
        this.btnUpdatePassword = findViewById(R.id.btnUpdatePassword);
        this.btnBack = findViewById(R.id.btnBack);

        FormUtils.clearErrorOnType(tilOldPassword, tilNewPassword, tilConfirmNewPassword);

        btnUpdatePassword.setOnClickListener(v -> updatePassword());
        btnBack.setOnClickListener(v -> finish());
        tvForgotOldPassword.setOnClickListener(v -> {
            Intent intent = new Intent(ChangePasswordActivity.this, ForgotPasswordActivity.class);
            intent.putExtra(LoginActivity.USERNAME_KEY, user.getUsername());
            startActivity(intent);
        });
    }

    private void updatePassword() {
        String oldPassword = etOldPassword.getText() == null ? "" : etOldPassword.getText().toString();
        String newPassword = etNewPassword.getText() == null ? "" : etNewPassword.getText().toString();
        String confirm = etConfirmNewPassword.getText() == null ? "" : etConfirmNewPassword.getText().toString();

        boolean valid = true;
        if (!userManager.checkPassword(user.getUsername(), oldPassword)) {
            tilOldPassword.setError(getString(R.string.error_old_password));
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

        userManager.setPassword(user.getUsername(), newPassword);
        Toast.makeText(this, R.string.change_password_done, Toast.LENGTH_SHORT).show();
        finish();
    }
}
