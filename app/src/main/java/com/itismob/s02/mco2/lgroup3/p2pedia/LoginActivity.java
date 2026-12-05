package com.itismob.s02.mco2.lgroup3.p2pedia;

import android.app.Activity;
import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.view.inputmethod.EditorInfo;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.EdgeToEdge;
import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AppCompatActivity;

import com.google.android.material.button.MaterialButton;
import com.google.android.material.checkbox.MaterialCheckBox;
import com.google.android.material.textfield.TextInputEditText;
import com.google.android.material.textfield.TextInputLayout;

public class LoginActivity extends AppCompatActivity {

    public static final String USERNAME_KEY = "USERNAME_KEY";

    private View root;
    private TextView tvUsernameLabel;
    private TextInputLayout tilUsername, tilPassword;
    private TextInputEditText etUsername, etPassword;
    private MaterialCheckBox cbRememberMe;
    private MaterialButton btnLogin, btnGoogle;
    private TextView tvForgotPassword, tvRegister;

    private UserManager userManager;
    private GoogleSignInHelper googleSignIn;

    private final ActivityResultLauncher<Intent> registerLauncher = registerForActivityResult(
            new ActivityResultContracts.StartActivityForResult(),
            result -> {
                if (result.getResultCode() == Activity.RESULT_OK && result.getData() != null) {
                    etUsername.setText(result.getData().getStringExtra(USERNAME_KEY));
                    etPassword.setText("");
                    etPassword.requestFocus();
                }
            });

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_login);
        this.root = findViewById(R.id.main);
        FormUtils.applyWindowInsets(root);

        this.userManager = new UserManager(this);
        this.googleSignIn = new GoogleSignInHelper(this);

        // Instantiate the views
        this.tvUsernameLabel = findViewById(R.id.tvUsernameLabel);
        this.tilUsername = findViewById(R.id.tilUsername);
        this.tilPassword = findViewById(R.id.tilPassword);
        this.etUsername = findViewById(R.id.etUsername);
        this.etPassword = findViewById(R.id.etPassword);
        this.cbRememberMe = findViewById(R.id.cbRememberMe);
        this.btnLogin = findViewById(R.id.btnLogin);
        this.btnGoogle = findViewById(R.id.btnGoogle);
        this.tvForgotPassword = findViewById(R.id.tvForgotPassword);
        this.tvRegister = findViewById(R.id.tvRegister);

        // Log in with the username OR the email of the account
        tvUsernameLabel.setText(R.string.label_username_or_email);
        etUsername.setHint(R.string.hint_username_or_email);

        String passedUsername = getIntent().getStringExtra(USERNAME_KEY);
        if (passedUsername != null) {
            etUsername.setText(passedUsername);
        }

        FormUtils.clearErrorOnType(tilUsername, tilPassword);

        btnLogin.setOnClickListener(v -> attemptLogin());

        etPassword.setOnEditorActionListener((v, actionId, event) -> {
            if (actionId == EditorInfo.IME_ACTION_DONE) {
                attemptLogin();
                return true;
            }
            return false;
        });

        tvForgotPassword.setOnClickListener(v -> {
            Intent intent = new Intent(LoginActivity.this, ForgotPasswordActivity.class);
            intent.putExtra(USERNAME_KEY, FormUtils.text(etUsername));
            startActivity(intent);
        });

        tvRegister.setOnClickListener(v ->
                registerLauncher.launch(new Intent(LoginActivity.this, RegisterActivity.class)));

        btnGoogle.setOnClickListener(v -> continueWithGoogle());

        // "Remember me": if this device has a remembered session, skip the log in screen.
        // The form stays hidden while the database is checked, so it does not flash.
        if (userManager.hasSession()) {
            root.setVisibility(View.INVISIBLE);
            userManager.checkRememberedLogin(user -> {
                if (isFinishing() || isDestroyed()) {
                    return;
                }
                if (user != null) {
                    goToMain();
                } else {
                    root.setVisibility(View.VISIBLE); // not remembered or expired: log in again
                }
            });
        }
    }

    private void attemptLogin() {
        String username = FormUtils.text(etUsername);
        String password = etPassword.getText() == null ? "" : etPassword.getText().toString();

        boolean valid = true;
        if (username.isEmpty()) {
            tilUsername.setError(getString(R.string.error_required));
            valid = false;
        }
        if (password.isEmpty()) {
            tilPassword.setError(getString(R.string.error_required));
            valid = false;
        }
        if (!valid) {
            return;
        }

        btnLogin.setEnabled(false); // no double taps while the password is checked
        userManager.login(username, password, cbRememberMe.isChecked(), result -> {
            if (isFinishing() || isDestroyed()) {
                return;
            }
            btnLogin.setEnabled(true);
            if (result.isSuccess()) {
                goToMain();
            } else if (result.getStatus() == AuthResult.Status.INVALID_CREDENTIALS) {
                tilPassword.setError(getString(R.string.login_error_invalid_any));
            } else {
                Toast.makeText(this, R.string.error_generic, Toast.LENGTH_SHORT).show();
            }
        });
    }

    // "Continue with Google": pick an account, then log in (or finish signing up the first time)
    private void continueWithGoogle() {
        btnGoogle.setEnabled(false);
        googleSignIn.signIn(new GoogleSignInHelper.Listener() {
            @Override
            public void onSignedIn(GoogleSignInHelper.GoogleAccount account) {
                userManager.loginWithGoogle(account, cbRememberMe.isChecked(), result -> {
                    if (isFinishing() || isDestroyed()) {
                        return;
                    }
                    btnGoogle.setEnabled(true);
                    if (result.isSuccess()) {
                        goToMain();
                    } else if (result.getStatus() == AuthResult.Status.USER_NOT_FOUND) {
                        // First time with this Google account: choose a username and add a mobile number
                        Intent intent = new Intent(LoginActivity.this, RegisterActivity.class);
                        intent.putExtra(RegisterActivity.GOOGLE_UID_KEY, account.uid);
                        intent.putExtra(RegisterActivity.GOOGLE_EMAIL_KEY, account.email);
                        intent.putExtra(RegisterActivity.GOOGLE_NAME_KEY, account.displayName);
                        intent.putExtra(RegisterActivity.REMEMBER_ME_KEY, cbRememberMe.isChecked());
                        startActivity(intent);
                    } else {
                        Toast.makeText(LoginActivity.this, R.string.error_generic, Toast.LENGTH_SHORT).show();
                    }
                });
            }

            @Override
            public void onCancelled() {
                btnGoogle.setEnabled(true);
            }

            @Override
            public void onFailed(int messageResId) {
                btnGoogle.setEnabled(true);
                Toast.makeText(LoginActivity.this, messageResId, Toast.LENGTH_LONG).show();
            }
        });
    }

    private void goToMain() {
        Intent intent = new Intent(this, MainActivity.class);
        intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
        startActivity(intent);
        finish();
    }
}
