package com.itismob.s02.mco2.lgroup3.p2pedia;

import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.text.Editable;
import android.view.View;
import android.widget.ImageButton;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.EdgeToEdge;
import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;

import com.google.android.material.button.MaterialButton;
import com.google.android.material.textfield.TextInputEditText;
import com.google.android.material.textfield.TextInputLayout;

/*
 * Edit profile. Name and photo save right away.
 * Changing the email or mobile number needs a 6-digit code first ("requiring verification").
 */
public class EditProfileActivity extends AppCompatActivity {

    private TextInputLayout tilFullName, tilEmail, tilMobile;
    private TextInputEditText etFullName, etEmail, etMobile;
    private TextView tvAvatarInitials, tvEmailStatus, tvMobileStatus, tvVerifyMessage, tvVerifyError, tvResendCode;
    private ImageView imgAvatar;
    private LinearLayout layoutVerify;
    private MaterialButton btnChangePhoto, btnSaveProfile;
    private ImageButton btnBack;
    private OtpInputHelper otpInput;

    private UserManager userManager;
    private User user;
    private String newPhotoUri;     // set when a new photo is picked
    private String sentCode;        // null = no code sent yet
    private String codeSentFor;     // the email|mobile the code was sent for

    // Opens the phone's photo picker
    private final ActivityResultLauncher<String[]> pickPhotoLauncher = registerForActivityResult(
            new ActivityResultContracts.OpenDocument(),
            uri -> {
                if (uri == null) {
                    return;
                }
                // keep permission to show the photo after the app restarts
                try {
                    getContentResolver().takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION);
                } catch (SecurityException ignored) {
                    // some pickers do not allow it; the photo still shows for now
                }
                newPhotoUri = uri.toString();
                showPhoto(newPhotoUri);
            });

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_edit_profile);
        FormUtils.applyWindowInsets(findViewById(R.id.main));

        this.userManager = new UserManager(this);
        this.user = userManager.getLoggedInUser();
        if (user == null) {
            finish();
            return;
        }

        // Instantiate the views
        this.tilFullName = findViewById(R.id.tilFullName);
        this.tilEmail = findViewById(R.id.tilEmail);
        this.tilMobile = findViewById(R.id.tilMobile);
        this.etFullName = findViewById(R.id.etFullName);
        this.etEmail = findViewById(R.id.etEmail);
        this.etMobile = findViewById(R.id.etMobile);
        this.tvAvatarInitials = findViewById(R.id.tvAvatarInitials);
        this.imgAvatar = findViewById(R.id.imgAvatar);
        this.tvEmailStatus = findViewById(R.id.tvEmailStatus);
        this.tvMobileStatus = findViewById(R.id.tvMobileStatus);
        this.layoutVerify = findViewById(R.id.layoutVerify);
        this.tvVerifyMessage = findViewById(R.id.tvVerifyMessage);
        this.tvVerifyError = findViewById(R.id.tvVerifyError);
        this.tvResendCode = findViewById(R.id.tvResendCode);
        this.btnChangePhoto = findViewById(R.id.btnChangePhoto);
        this.btnSaveProfile = findViewById(R.id.btnSaveProfile);
        this.btnBack = findViewById(R.id.btnBack);
        this.otpInput = new OtpInputHelper(findViewById(R.id.layoutOtp));

        imgAvatar.setClipToOutline(true);

        // Fill in the current details
        etFullName.setText(user.getFullName());
        etEmail.setText(user.getEmail());
        etMobile.setText(user.getMobile());
        tvAvatarInitials.setText(user.getInitials());
        showPhoto(user.getPhotoUri());

        FormUtils.clearErrorOnType(tilFullName, tilEmail, tilMobile);

        // Re-check whether verification is needed whenever email or mobile changes
        FormUtils.SimpleTextWatcher contactWatcher = new FormUtils.SimpleTextWatcher() {
            @Override
            public void afterTextChanged(Editable s) {
                updateVerificationState();
            }
        };
        etEmail.addTextChangedListener(contactWatcher);
        etMobile.addTextChangedListener(contactWatcher);

        btnChangePhoto.setOnClickListener(v -> pickPhotoLauncher.launch(new String[]{"image/*"}));
        btnSaveProfile.setOnClickListener(v -> onSaveClicked());
        tvResendCode.setOnClickListener(v -> sendCode());
        btnBack.setOnClickListener(v -> finish());

        updateVerificationState();
    }

    private boolean emailChanged() {
        return !FormUtils.text(etEmail).equalsIgnoreCase(user.getEmail());
    }

    private boolean mobileChanged() {
        return !mobileText().equals(user.getMobile());
    }

    private String mobileText() {
        return FormUtils.text(etMobile).replace(" ", "");
    }

    private void updateVerificationState() {
        setStatus(tvEmailStatus, emailChanged());
        setStatus(tvMobileStatus, mobileChanged());

        boolean contactChanged = emailChanged() || mobileChanged();
        String currentContact = FormUtils.text(etEmail) + "|" + mobileText();

        // If the details changed after a code was sent, a new code is needed
        if (!contactChanged || (sentCode != null && !currentContact.equals(codeSentFor))) {
            sentCode = null;
            layoutVerify.setVisibility(View.GONE);
        }

        if (!contactChanged) {
            btnSaveProfile.setText(R.string.edit_save);
        } else if (sentCode == null) {
            btnSaveProfile.setText(R.string.edit_send_code);
        } else {
            btnSaveProfile.setText(R.string.edit_verify_save);
        }
    }

    private void setStatus(TextView statusView, boolean changed) {
        statusView.setText(changed ? R.string.edit_needs_verification : R.string.profile_verified);
        statusView.setTextColor(ContextCompat.getColor(this,
                changed ? R.color.p2p_warning : R.color.p2p_success));
    }

    private void onSaveClicked() {
        if (!validateFields()) {
            return;
        }

        boolean contactChanged = emailChanged() || mobileChanged();
        if (!contactChanged) {
            save();
        } else if (sentCode == null) {
            sendCode();
        } else if (!otpInput.isComplete()) {
            showCodeError(getString(R.string.error_code_incomplete));
        } else if (!otpInput.getCode().equals(sentCode)) {
            showCodeError(getString(R.string.error_code_wrong));
            otpInput.clear();
        } else {
            save();
        }
    }

    private boolean validateFields() {
        boolean valid = true;
        if (FormUtils.text(etFullName).isEmpty()) {
            tilFullName.setError(getString(R.string.error_required));
            valid = false;
        }
        if (!UserManager.isValidEmail(FormUtils.text(etEmail))) {
            tilEmail.setError(getString(R.string.error_email_format));
            valid = false;
        }
        if (!UserManager.isValidMobile(mobileText())) {
            tilMobile.setError(getString(R.string.error_mobile_format));
            valid = false;
        }
        return valid;
    }

    private void sendCode() {
        // Send to the new mobile number if it changed, otherwise to the new email
        String destination = mobileChanged()
                ? UserManager.formatMobile(mobileText())
                : FormUtils.text(etEmail);

        // TODO (Firebase): send a real SMS/email
        sentCode = UserManager.generateCode();
        codeSentFor = FormUtils.text(etEmail) + "|" + mobileText();
        Toast.makeText(this, getString(R.string.demo_code_toast, sentCode), Toast.LENGTH_LONG).show();

        tvVerifyMessage.setText(getString(R.string.edit_verify_message, destination));
        tvVerifyError.setVisibility(View.GONE);
        layoutVerify.setVisibility(View.VISIBLE);
        btnSaveProfile.setText(R.string.edit_verify_save);
        otpInput.clear();
    }

    private void showCodeError(String message) {
        tvVerifyError.setText(message);
        tvVerifyError.setVisibility(View.VISIBLE);
    }

    private void save() {
        user.setFullName(FormUtils.text(etFullName));
        user.setEmail(FormUtils.text(etEmail));
        user.setMobile(mobileText());
        if (newPhotoUri != null) {
            user.setPhotoUri(newPhotoUri);
        }
        userManager.saveUser(user);

        Toast.makeText(this, R.string.edit_saved, Toast.LENGTH_SHORT).show();
        finish(); // MainActivity.onResume() refreshes the Profile tab
    }

    private void showPhoto(String photoUri) {
        if (photoUri == null) {
            imgAvatar.setVisibility(View.GONE);
            return;
        }
        try {
            imgAvatar.setImageURI(Uri.parse(photoUri));
            imgAvatar.setVisibility(View.VISIBLE);
        } catch (SecurityException e) {
            imgAvatar.setVisibility(View.GONE);
        }
    }
}
