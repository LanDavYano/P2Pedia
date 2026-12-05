package com.itismob.s02.mco2.lgroup3.p2pedia;

import android.content.Intent;
import android.os.Bundle;
import android.os.CountDownTimer;
import android.view.View;
import android.widget.ImageButton;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AppCompatActivity;

import com.google.android.material.button.MaterialButton;

import java.util.Locale;

/*
 * Enter the 6-digit reset code sent by ForgotPasswordActivity.
 * The code is checked against UserDatabase: it expires in 10 minutes, can be used once,
 * and allows 5 wrong tries. A correct code gives a one-time token for NewPasswordActivity.
 */
public class ResetCodeActivity extends AppCompatActivity {

    public static final String DESTINATION_KEY = "DESTINATION_KEY";
    public static final String METHOD_KEY = "METHOD_KEY";

    private static final long RESEND_WAIT_MS = 45_000;

    private TextView tvCodeSubtitle, tvCodeError, tvResend, tvSwitchMethod;
    private MaterialButton btnVerifyCode;
    private ImageButton btnBack;
    private OtpInputHelper otpInput;

    private UserManager userManager;
    private String username;
    private String method;
    private CountDownTimer resendTimer;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_reset_code);
        FormUtils.applyWindowInsets(findViewById(R.id.main));

        this.userManager = new UserManager(this);

        // Data from ForgotPasswordActivity
        Intent intent = getIntent();
        this.username = intent.getStringExtra(LoginActivity.USERNAME_KEY);
        this.method = intent.getStringExtra(METHOD_KEY);
        if (this.method == null) {
            this.method = ForgotPasswordActivity.METHOD_SMS;
        }
        String destination = intent.getStringExtra(DESTINATION_KEY);

        // Instantiate the views
        this.tvCodeSubtitle = findViewById(R.id.tvCodeSubtitle);
        this.tvCodeError = findViewById(R.id.tvCodeError);
        this.tvResend = findViewById(R.id.tvResend);
        this.tvSwitchMethod = findViewById(R.id.tvSwitchMethod);
        this.btnVerifyCode = findViewById(R.id.btnVerifyCode);
        this.btnBack = findViewById(R.id.btnBack);
        this.otpInput = new OtpInputHelper(findViewById(R.id.layoutOtp));

        tvCodeSubtitle.setText(getString(R.string.reset_code_subtitle, destination));

        btnVerifyCode.setOnClickListener(v -> verifyCode());
        tvResend.setOnClickListener(v -> resendCode());
        tvSwitchMethod.setOnClickListener(v -> finish()); // back to choose SMS / Email
        btnBack.setOnClickListener(v -> finish());

        startResendTimer();
        otpInput.focusFirst();
    }

    private void verifyCode() {
        if (!otpInput.isComplete()) {
            showError(getString(R.string.error_code_incomplete));
            return;
        }

        btnVerifyCode.setEnabled(false);
        userManager.verifyResetCode(username, otpInput.getCode(), result -> {
            if (isFinishing() || isDestroyed()) {
                return;
            }
            btnVerifyCode.setEnabled(true);

            if (result.isSuccess()) {
                tvCodeError.setVisibility(View.GONE);
                Intent intent = new Intent(ResetCodeActivity.this, NewPasswordActivity.class);
                intent.putExtra(LoginActivity.USERNAME_KEY, username);
                intent.putExtra(NewPasswordActivity.RESET_TOKEN_KEY, result.getValue());
                startActivity(intent);
                finish();
                return;
            }

            if (result.getStatus() == AuthResult.Status.CODE_WRONG) {
                showError(getString(R.string.error_code_wrong));
            } else if (result.getStatus() == AuthResult.Status.CODE_EXPIRED) {
                showError(getString(R.string.error_code_expired));
                allowResendNow();
            } else if (result.getStatus() == AuthResult.Status.TOO_MANY_ATTEMPTS) {
                showError(getString(R.string.error_code_too_many));
                allowResendNow();
            } else {
                showError(getString(R.string.error_generic));
            }
            otpInput.clear();
        });
    }

    private void resendCode() {
        tvResend.setEnabled(false);
        // A new code replaces the old one in the database
        userManager.requestPasswordReset(username, method, result -> {
            if (isFinishing() || isDestroyed()) {
                return;
            }
            if (!result.isSuccess()) {
                tvResend.setEnabled(true);
                showError(getString(R.string.error_generic));
                return;
            }
            // TODO (Firebase): send a real SMS/email
            Toast.makeText(this, getString(R.string.demo_code_toast, result.getValue()), Toast.LENGTH_LONG).show();
            tvCodeError.setVisibility(View.GONE);
            otpInput.clear();
            startResendTimer();
        });
    }

    private void startResendTimer() {
        tvResend.setEnabled(false);
        if (resendTimer != null) {
            resendTimer.cancel();
        }
        resendTimer = new CountDownTimer(RESEND_WAIT_MS, 1000) {
            @Override
            public void onTick(long millisUntilFinished) {
                long seconds = millisUntilFinished / 1000;
                String time = String.format(Locale.getDefault(), "%d:%02d", seconds / 60, seconds % 60);
                tvResend.setText(getString(R.string.reset_code_resend_in, time));
            }

            @Override
            public void onFinish() {
                tvResend.setText(R.string.reset_code_resend);
                tvResend.setEnabled(true);
            }
        }.start();
    }

    // The old code can no longer be used, so let the user ask for a new one without waiting
    private void allowResendNow() {
        if (resendTimer != null) {
            resendTimer.cancel();
        }
        tvResend.setText(R.string.reset_code_resend);
        tvResend.setEnabled(true);
    }

    private void showError(String message) {
        tvCodeError.setText(message);
        tvCodeError.setVisibility(View.VISIBLE);
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        if (resendTimer != null) {
            resendTimer.cancel();
        }
    }
}
