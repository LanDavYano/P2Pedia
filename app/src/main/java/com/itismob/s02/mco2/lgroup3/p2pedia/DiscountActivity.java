package com.itismob.s02.mco2.lgroup3.p2pedia;

import android.database.Cursor;
import android.net.Uri;
import android.os.Bundle;
import android.provider.OpenableColumns;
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
import com.google.android.material.button.MaterialButtonToggleGroup;
import com.google.android.material.textfield.TextInputEditText;
import com.google.android.material.textfield.TextInputLayout;

/*
 * Discount eligibility. One screen for Student / Senior / PWD:
 * the texts change when a different type is selected.
 * The application is saved to the user's row in UserDatabase (through UserManager).
 */
public class DiscountActivity extends AppCompatActivity {

    private static final String[] ALLOWED_FILES = {"image/*", "application/pdf"};

    private MaterialButtonToggleGroup toggleDiscountType;
    private TextView tvDiscountDescription, tvIdFieldLabel, tvUploadLabel;
    private TextInputLayout tilIdField;
    private TextInputEditText etIdField;
    private LinearLayout tileUploadFront, tileUploadBack;
    private ImageView imgUploadFront, imgUploadBack;
    private TextView tvUploadFrontHint, tvUploadBackTitle, tvUploadBackHint;
    private MaterialButton btnSubmitDiscount;
    private ImageButton btnBack;

    private UserManager userManager;
    private User user;
    private String selectedType = UserManager.DISCOUNT_STUDENT;
    private Uri frontUri, backUri;

    private final ActivityResultLauncher<String[]> pickFrontLauncher = registerForActivityResult(
            new ActivityResultContracts.OpenDocument(),
            uri -> {
                if (uri != null) {
                    frontUri = uri;
                    markTileDone(tileUploadFront, imgUploadFront, tvUploadFrontHint, uri);
                }
            });

    private final ActivityResultLauncher<String[]> pickBackLauncher = registerForActivityResult(
            new ActivityResultContracts.OpenDocument(),
            uri -> {
                if (uri != null) {
                    backUri = uri;
                    markTileDone(tileUploadBack, imgUploadBack, tvUploadBackHint, uri);
                }
            });

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_discount);
        FormUtils.applyWindowInsets(findViewById(R.id.main));

        this.userManager = new UserManager(this);

        // Instantiate the views
        this.toggleDiscountType = findViewById(R.id.toggleDiscountType);
        this.tvDiscountDescription = findViewById(R.id.tvDiscountDescription);
        this.tvIdFieldLabel = findViewById(R.id.tvIdFieldLabel);
        this.tvUploadLabel = findViewById(R.id.tvUploadLabel);
        this.tilIdField = findViewById(R.id.tilIdField);
        this.etIdField = findViewById(R.id.etIdField);
        this.tileUploadFront = findViewById(R.id.tileUploadFront);
        this.tileUploadBack = findViewById(R.id.tileUploadBack);
        this.imgUploadFront = findViewById(R.id.imgUploadFront);
        this.imgUploadBack = findViewById(R.id.imgUploadBack);
        this.tvUploadFrontHint = findViewById(R.id.tvUploadFrontHint);
        this.tvUploadBackTitle = findViewById(R.id.tvUploadBackTitle);
        this.tvUploadBackHint = findViewById(R.id.tvUploadBackHint);
        this.btnSubmitDiscount = findViewById(R.id.btnSubmitDiscount);
        this.btnBack = findViewById(R.id.btnBack);

        FormUtils.clearErrorOnType(tilIdField);

        toggleDiscountType.addOnButtonCheckedListener((group, checkedId, isChecked) -> {
            if (isChecked) {
                showType(checkedId, true);
            }
        });

        tileUploadFront.setOnClickListener(v -> pickFrontLauncher.launch(ALLOWED_FILES));
        tileUploadBack.setOnClickListener(v -> pickBackLauncher.launch(ALLOWED_FILES));
        btnSubmitDiscount.setOnClickListener(v -> submit());
        btnBack.setOnClickListener(v -> finish());

        // Load the logged-in user from the database
        btnSubmitDiscount.setEnabled(false);
        userManager.getLoggedInUser(loggedIn -> {
            if (isFinishing() || isDestroyed()) {
                return;
            }
            if (loggedIn == null) {
                finish(); // session ended; the Profile tab sends the user to Log in
                return;
            }
            this.user = loggedIn;
            showSavedApplication();
            btnSubmitDiscount.setEnabled(true);
        });
    }

    // If the user already applied, start on their type with their details
    private void showSavedApplication() {
        int startButton = R.id.btnTypeStudent;
        if (UserManager.DISCOUNT_SENIOR.equals(user.getDiscountType())) {
            startButton = R.id.btnTypeSenior;
        } else if (UserManager.DISCOUNT_PWD.equals(user.getDiscountType())) {
            startButton = R.id.btnTypePwd;
        }
        toggleDiscountType.check(startButton);
        showType(startButton, false);
        etIdField.setText(user.getDiscountIdInfo());
    }

    // Changes the texts for Student / Senior / PWD
    private void showType(int buttonId, boolean clearField) {
        if (buttonId == R.id.btnTypeSenior) {
            selectedType = UserManager.DISCOUNT_SENIOR;
            tvDiscountDescription.setText(R.string.discount_desc_senior);
            tvIdFieldLabel.setText(R.string.discount_field_senior);
            etIdField.setHint(R.string.discount_hint_senior);
            tvUploadLabel.setText(R.string.discount_upload_senior);
            tvUploadBackTitle.setText(R.string.discount_back);
        } else if (buttonId == R.id.btnTypePwd) {
            selectedType = UserManager.DISCOUNT_PWD;
            tvDiscountDescription.setText(R.string.discount_desc_pwd);
            tvIdFieldLabel.setText(R.string.discount_field_pwd);
            etIdField.setHint(R.string.discount_hint_pwd);
            tvUploadLabel.setText(R.string.discount_upload_pwd);
            tvUploadBackTitle.setText(R.string.discount_back);
        } else {
            selectedType = UserManager.DISCOUNT_STUDENT;
            tvDiscountDescription.setText(R.string.discount_desc_student);
            tvIdFieldLabel.setText(R.string.discount_field_student);
            etIdField.setHint(R.string.discount_hint_student);
            tvUploadLabel.setText(R.string.discount_upload_student);
            tvUploadBackTitle.setText(R.string.discount_back_student);
        }
        if (clearField) {
            etIdField.setText("");
        }
        tilIdField.setError(null);
    }

    private void markTileDone(LinearLayout tile, ImageView icon, TextView hint, Uri uri) {
        tile.setBackgroundResource(R.drawable.bg_upload_tile_done);
        icon.setImageResource(R.drawable.ic_check_circle);
        icon.setColorFilter(ContextCompat.getColor(this, R.color.p2p_success));
        String name = getFileName(uri);
        hint.setText(name != null ? name : getString(R.string.discount_added));
    }

    // Reads the picked file's name, e.g. "student_id.jpg"
    private String getFileName(Uri uri) {
        try (Cursor cursor = getContentResolver().query(uri,
                new String[]{OpenableColumns.DISPLAY_NAME}, null, null, null)) {
            if (cursor != null && cursor.moveToFirst()) {
                return cursor.getString(0);
            }
        } catch (Exception ignored) {
            // name is optional
        }
        return null;
    }

    private void submit() {
        if (user == null) {
            return; // still loading
        }
        String idInfo = FormUtils.text(etIdField);
        if (idInfo.isEmpty()) {
            tilIdField.setError(getString(R.string.error_required));
            return;
        }
        if (frontUri == null) {
            Toast.makeText(this, R.string.discount_need_front, Toast.LENGTH_SHORT).show();
            return;
        }

        // TODO (Firebase): upload frontUri / backUri to storage for review.
        User updated = user.copy();
        updated.setDiscountType(selectedType);
        updated.setDiscountStatus(UserManager.STATUS_PENDING);
        updated.setDiscountIdInfo(idInfo);

        btnSubmitDiscount.setEnabled(false);
        userManager.saveUser(updated, result -> {
            if (isFinishing() || isDestroyed()) {
                return;
            }
            btnSubmitDiscount.setEnabled(true);
            if (!result.isSuccess()) {
                Toast.makeText(this, R.string.error_generic, Toast.LENGTH_SHORT).show();
                return;
            }
            Toast.makeText(this, R.string.discount_submitted, Toast.LENGTH_LONG).show();
            finish(); // MainActivity.onResume() refreshes the Profile tab
        });
    }
}
