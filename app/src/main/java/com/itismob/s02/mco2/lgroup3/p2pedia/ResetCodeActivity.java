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
 */
public class ResetCodeActivity extends AppCompatActivity {

    public static final String DESTINATION_KEY = "DESTINATION_KEY";
    public static final String CODE_KEY = "CODE_KEY";

    private static final long RESEND_WAIT_MS = 45_000;

    private TextView tvCodeSubtitle, tvCodeError, tvResend, tvSwitchMethod;
    private MaterialButton btnVerifyCode;
    private ImageButton btnBack;
    private OtpInputHelper otpInput;

    private String username;
    private String expectedCode;
    private CountDownTimer resendTimer;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_reset_code);
        FormUtils.applyWindowInsets(findViewById(R.id.main));

        // Data from ForgotPasswordActivity
        Intent intent = getIntent();
        this.username = intent.getStringExtra(LoginActivity.USERNAME_KEY);
        this.expectedCode = intent.getStringExtra(CODE_KEY);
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
        if (!otpInput.getCode().equals(expectedCode)) {
            showError(getString(R.string.error_code_wrong));
            otpInput.clear();
            return;
        }

        tvCodeError.setVisibility(View.GONE);
        Intent intent = new Intent(ResetCodeActivity.this, NewPasswordActivity.class);
        intent.putExtra(LoginActivity.USERNAME_KEY, username);
        startActivity(intent);
        finish();
    }

    private void resendCode() {
        // TODO (Firebase): send a real SMS/email
        this.expectedCode = UserManager.generateCode();
        Toast.makeText(this, getString(R.string.demo_code_toast, expectedCode), Toast.LENGTH_LONG).show();
        otpInput.clear();
        startResendTimer();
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
