package com.itismob.s02.mco2.lgroup3.p2pedia;

import android.content.Intent;
import android.os.Bundle;
import android.os.CountDownTimer;
import android.view.View;
import android.widget.ImageButton;
import android.widget.TextView;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AppCompatActivity;

import com.google.android.material.button.MaterialButton;

import java.util.Locale;

/*
 * Emails the 6-digit reset code (EmailJS), then checks what the user types against UserDatabase:
 * the code expires in 10 minutes, can be used once, and allows 5 wrong tries.
 * A correct code gives a one-time token for NewPasswordActivity.
 */
public class ResetCodeActivity extends AppCompatActivity {

    public static final String DESTINATION_KEY = "DESTINATION_KEY";

    private static final String KEY_CODE_SENT = "code_sent";
    private static final long RESEND_WAIT_MS = 45_000;

    private TextView tvCodeSubtitle, tvCodeError, tvResend, tvSwitchMethod;
    private MaterialButton btnVerifyCode;
    private ImageButton btnBack;
    private OtpInputHelper otpInput;

    private UserManager userManager;
    private String username, destination;
    private boolean codeSent = false;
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
        this.destination = intent.getStringExtra(DESTINATION_KEY);

        // Instantiate the views
        this.tvCodeSubtitle = findViewById(R.id.tvCodeSubtitle);
        this.tvCodeError = findViewById(R.id.tvCodeError);
        this.tvResend = findViewById(R.id.tvResend);
        this.tvSwitchMethod = findViewById(R.id.tvSwitchMethod);
        this.btnVerifyCode = findViewById(R.id.btnVerifyCode);
        this.btnBack = findViewById(R.id.btnBack);
        this.otpInput = new OtpInputHelper(findViewById(R.id.layoutOtp));

        btnVerifyCode.setOnClickListener(v -> verifyCode());
        tvResend.setOnClickListener(v -> sendCode());
        tvSwitchMethod.setOnClickListener(v -> finish()); // "Wrong account? Go back"
        btnBack.setOnClickListener(v -> finish());

        if (savedInstanceState == null) {
            sendCode();                                     // first time on this screen: email the code
        } else if (savedInstanceState.getBoolean(KEY_CODE_SENT)) {
            codeSent = true;                                // screen rotated: keep the code already sent
            showCodeSent();
            allowResendNow();
        } else {
            allowResendNow();
        }
    }

    @Override
    protected void onSaveInstanceState(Bundle outState) {
        super.onSaveInstanceState(outState);
        outState.putBoolean(KEY_CODE_SENT, codeSent);
    }

    // Emails a new code (it replaces any earlier one)
    private void sendCode() {
        codeSent = false;
        tvCodeSubtitle.setText(getString(R.string.reset_code_sending, destination));
        tvCodeError.setVisibility(View.GONE);
        tvResend.setEnabled(false);
        btnVerifyCode.setEnabled(false);
        otpInput.clear();

        userManager.sendEmailResetCode(username, result -> {
            if (isFinishing() || isDestroyed()) {
                return;
            }
            if (result.isSuccess()) {
                codeSent = true;
                showCodeSent();
                startResendTimer();
            } else if (result.getStatus() == AuthResult.Status.SEND_FAILED) {
                tvCodeSubtitle.setText(getString(R.string.reset_code_not_sent, destination));
                showError(getString(R.string.error_email_send_failed));
                allowResendNow();
            } else {
                showError(getString(R.string.error_generic));
                allowResendNow();
            }
        });
    }

    private void showCodeSent() {
        tvCodeSubtitle.setText(getString(R.string.reset_code_subtitle, destination));
        btnVerifyCode.setEnabled(true);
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

    // Let the user ask for a new code right away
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
