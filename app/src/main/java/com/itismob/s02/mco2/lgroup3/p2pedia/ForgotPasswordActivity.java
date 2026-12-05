package com.itismob.s02.mco2.lgroup3.p2pedia;

import android.content.Intent;
import android.os.Bundle;
import android.text.Editable;
import android.widget.ImageButton;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AppCompatActivity;

import com.google.android.material.button.MaterialButton;
import com.google.android.material.radiobutton.MaterialRadioButton;
import com.google.android.material.textfield.TextInputEditText;
import com.google.android.material.textfield.TextInputLayout;

/*
 * Forgot password: enter username, choose SMS or Email, then send a 6-digit code.
 * The code is saved (hashed) in UserDatabase and expires in 10 minutes.
 */
public class ForgotPasswordActivity extends AppCompatActivity {

    public static final String METHOD_SMS = UserDatabase.METHOD_SMS;
    public static final String METHOD_EMAIL = UserDatabase.METHOD_EMAIL;

    private TextInputLayout tilUsername;
    private TextInputEditText etUsername;
    private LinearLayout layoutOptionSms, layoutOptionEmail;
    private MaterialRadioButton rbSms, rbEmail;
    private TextView tvSmsDestination, tvEmailDestination, tvBackToLogin;
    private MaterialButton btnSendCode;
    private ImageButton btnBack;

    private UserManager userManager;
    private String selectedMethod = METHOD_SMS;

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
        this.tvSmsDestination = findViewById(R.id.tvSmsDestination);
        this.tvEmailDestination = findViewById(R.id.tvEmailDestination);
        this.tvBackToLogin = findViewById(R.id.tvBackToLogin);
        this.btnSendCode = findViewById(R.id.btnSendCode);
        this.btnBack = findViewById(R.id.btnBack);

        // Show where the code will go as soon as a known username is typed
        etUsername.addTextChangedListener(new FormUtils.SimpleTextWatcher() {
            @Override
            public void afterTextChanged(Editable s) {
                tilUsername.setError(null);
                updateDestinations();
            }
        });

        // Username from the Log in or Change password screen
        String passedUsername = getIntent().getStringExtra(LoginActivity.USERNAME_KEY);
        if (passedUsername != null) {
            etUsername.setText(passedUsername);
        }

        layoutOptionSms.setOnClickListener(v -> selectMethod(METHOD_SMS));
        layoutOptionEmail.setOnClickListener(v -> selectMethod(METHOD_EMAIL));
        btnSendCode.setOnClickListener(v -> sendCode());
        btnBack.setOnClickListener(v -> finish());
        tvBackToLogin.setOnClickListener(v -> finish());

        updateDestinations();
    }

    private void selectMethod(String method) {
        this.selectedMethod = method;
        boolean sms = METHOD_SMS.equals(method);
        rbSms.setChecked(sms);
        rbEmail.setChecked(!sms);
        layoutOptionSms.setBackgroundResource(sms ? R.drawable.bg_option_selected : R.drawable.bg_card_outline);
        layoutOptionEmail.setBackgroundResource(sms ? R.drawable.bg_card_outline : R.drawable.bg_option_selected);
    }

    private void updateDestinations() {
        String typed = FormUtils.text(etUsername);
        if (typed.isEmpty()) {
            showDestinations(null);
            return;
        }
        userManager.getUser(typed, user -> {
            // Ignore answers for text that has changed since (the user kept typing)
            if (isFinishing() || isDestroyed() || !typed.equals(FormUtils.text(etUsername))) {
                return;
            }
            showDestinations(user);
        });
    }

    private void showDestinations(User user) {
        if (user == null) {
            tvSmsDestination.setText(R.string.forgot_enter_username_first);
            tvEmailDestination.setText(R.string.forgot_enter_username_first);
        } else {
            tvSmsDestination.setText(getString(R.string.forgot_to_destination, UserManager.maskMobile(user.getMobile())));
            tvEmailDestination.setText(getString(R.string.forgot_to_destination, UserManager.maskEmail(user.getEmail())));
        }
    }

    private void sendCode() {
        String username = FormUtils.text(etUsername);
        if (username.isEmpty()) {
            tilUsername.setError(getString(R.string.error_required));
            return;
        }

        btnSendCode.setEnabled(false);
        userManager.requestPasswordReset(username, selectedMethod, result -> {
            if (isFinishing() || isDestroyed()) {
                return;
            }
            btnSendCode.setEnabled(true);

            if (result.getStatus() == AuthResult.Status.USER_NOT_FOUND) {
                tilUsername.setError(getString(R.string.error_username_not_found));
                return;
            }
            if (!result.isSuccess()) {
                Toast.makeText(this, R.string.error_generic, Toast.LENGTH_SHORT).show();
                return;
            }

            User user = result.getUser();
            String destination = METHOD_SMS.equals(selectedMethod)
                    ? UserManager.maskMobile(user.getMobile())
                    : UserManager.maskEmail(user.getEmail());

            // TODO (Firebase): send the code by SMS/email. For now it is shown in a Toast for testing.
            Toast.makeText(this, getString(R.string.demo_code_toast, result.getValue()), Toast.LENGTH_LONG).show();

            // The code itself is NOT passed on: ResetCodeActivity checks it against the database
            Intent intent = new Intent(ForgotPasswordActivity.this, ResetCodeActivity.class);
            intent.putExtra(LoginActivity.USERNAME_KEY, user.getUsername());
            intent.putExtra(ResetCodeActivity.DESTINATION_KEY, destination);
            intent.putExtra(ResetCodeActivity.METHOD_KEY, selectedMethod);
            startActivity(intent);
        });
    }
}
