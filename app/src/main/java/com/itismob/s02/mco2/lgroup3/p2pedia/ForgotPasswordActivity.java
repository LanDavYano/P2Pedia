package com.itismob.s02.mco2.lgroup3.p2pedia;

import android.content.Intent;
import android.os.Bundle;
import android.text.Editable;
import android.view.View;
import android.widget.ImageButton;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AppCompatActivity;

import com.google.android.material.button.MaterialButton;
import com.google.android.material.radiobutton.MaterialRadioButton;
import com.google.android.material.textfield.TextInputEditText;
import com.google.android.material.textfield.TextInputLayout;

/*
 * Forgot password: enter username, then ResetCodeActivity emails a 6-digit code
 * (through EmailJS) to the email address of that account.
 * The SMS option is hidden: sending real SMS needs a paid Firebase plan.
 */
public class ForgotPasswordActivity extends AppCompatActivity {

    public static final String METHOD_SMS = UserDatabase.METHOD_SMS;
    public static final String METHOD_EMAIL = UserDatabase.METHOD_EMAIL;

    private TextInputLayout tilUsername;
    private TextInputEditText etUsername;
    private LinearLayout layoutOptionSms, layoutOptionEmail;
    private MaterialRadioButton rbSms, rbEmail;
    private TextView tvEmailDestination, tvBackToLogin;
    private MaterialButton btnSendCode;
    private ImageButton btnBack;

    private UserManager userManager;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_forgot_password);
        FormUtils.applyWindowInsets(findViewById(R.id.main));

        this.userManager = new UserManager(this);

        // Instantiate the views
        this.tilUsername = findViewById(R.id.tilUsername);
        this.etUsername = findViewById(R.id.etUsername);
        this.layoutOptionSms = findViewById(R.id.layoutOptionSms);
        this.layoutOptionEmail = findViewById(R.id.layoutOptionEmail);
        this.rbSms = findViewById(R.id.rbSms);
        this.rbEmail = findViewById(R.id.rbEmail);
        this.tvEmailDestination = findViewById(R.id.tvEmailDestination);
        this.tvBackToLogin = findViewById(R.id.tvBackToLogin);
        this.btnSendCode = findViewById(R.id.btnSendCode);
        this.btnBack = findViewById(R.id.btnBack);

        // Email is the only method: hide SMS and show Email as selected
        layoutOptionSms.setVisibility(View.GONE);
        rbSms.setChecked(false);
        rbEmail.setChecked(true);
        layoutOptionEmail.setBackgroundResource(R.drawable.bg_option_selected);

        // Show where the code will go as soon as a known username is typed
        etUsername.addTextChangedListener(new FormUtils.SimpleTextWatcher() {
            @Override
            public void afterTextChanged(Editable s) {
                tilUsername.setError(null);
                updateDestination();
            }
        });

        // Username from the Log in or Change password screen
        String passedUsername = getIntent().getStringExtra(LoginActivity.USERNAME_KEY);
        if (passedUsername != null) {
            etUsername.setText(passedUsername);
        }

        btnSendCode.setOnClickListener(v -> sendCode());
        btnBack.setOnClickListener(v -> finish());
        tvBackToLogin.setOnClickListener(v -> finish());

        updateDestination();
    }

    private void updateDestination() {
        String typed = FormUtils.text(etUsername);
        if (typed.isEmpty()) {
            showDestination(null);
            return;
        }
        userManager.getUser(typed, user -> {
            // Ignore answers for text that has changed since (the user kept typing)
            if (isFinishing() || isDestroyed() || !typed.equals(FormUtils.text(etUsername))) {
                return;
            }
            showDestination(user);
        });
    }

    private void showDestination(User user) {
        if (user == null) {
            tvEmailDestination.setText(R.string.forgot_enter_username_first);
        } else {
            tvEmailDestination.setText(getString(R.string.forgot_to_destination, UserManager.maskEmail(user.getEmail())));
        }
    }

    private void sendCode() {
        String username = FormUtils.text(etUsername);
        if (username.isEmpty()) {
            tilUsername.setError(getString(R.string.error_required));
            return;
        }

        // Check the account exists; ResetCodeActivity then emails the code
        btnSendCode.setEnabled(false);
        userManager.getUser(username, user -> {
            if (isFinishing() || isDestroyed()) {
                return;
            }
            btnSendCode.setEnabled(true);
            if (user == null) {
                tilUsername.setError(getString(R.string.error_username_not_found));
                return;
            }

            Intent intent = new Intent(ForgotPasswordActivity.this, ResetCodeActivity.class);
            intent.putExtra(LoginActivity.USERNAME_KEY, user.getUsername());
            intent.putExtra(ResetCodeActivity.DESTINATION_KEY, UserManager.maskEmail(user.getEmail()));
            startActivity(intent);
        });
    }
}
