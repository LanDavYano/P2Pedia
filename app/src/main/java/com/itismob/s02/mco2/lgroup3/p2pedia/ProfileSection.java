package com.itismob.s02.mco2.lgroup3.p2pedia;

import android.content.Intent;
import android.graphics.Color;
import android.graphics.drawable.ColorDrawable;
import android.net.Uri;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.button.MaterialButton;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.android.material.materialswitch.MaterialSwitch;

import java.util.ArrayList;
import java.util.List;

/*
 * Runs the Profile tab (layout_profile.xml inside container4 of MainActivity).
 * Kept in its own class so MainActivity only needs a few extra lines.
 */
public class ProfileSection {

    private final AppCompatActivity activity;
    private final UserManager userManager;

    private TextView tvAvatarInitials, tvProfileName, tvProfileEmail, tvFareChip;
    private ImageView imgAvatar, imgDiscountType;
    private MaterialButton btnEditProfile, btnApplyDiscount;
    private RecyclerView rvProfileDetails;
    private LinearLayout layoutDiscountApply, layoutDiscountStatus, rowDiscount, rowChangePassword, rowLogout;
    private TextView tvDiscountType, tvDiscountRequirement, tvDiscountStatus;
    private MaterialSwitch switchRouteAlerts;

    private ProfileDetailAdapter detailAdapter;
    private User user;

    public ProfileSection(AppCompatActivity activity, View root) {
        this.activity = activity;
        this.userManager = new UserManager(activity);

        // Instantiate the views
        this.tvAvatarInitials = root.findViewById(R.id.tvAvatarInitials);
        this.imgAvatar = root.findViewById(R.id.imgAvatar);
        this.tvProfileName = root.findViewById(R.id.tvProfileName);
        this.tvProfileEmail = root.findViewById(R.id.tvProfileEmail);
        this.tvFareChip = root.findViewById(R.id.tvFareChip);
        this.btnEditProfile = root.findViewById(R.id.btnEditProfile);
        this.rvProfileDetails = root.findViewById(R.id.rvProfileDetails);
        this.layoutDiscountApply = root.findViewById(R.id.layoutDiscountApply);
        this.layoutDiscountStatus = root.findViewById(R.id.layoutDiscountStatus);
        this.btnApplyDiscount = root.findViewById(R.id.btnApplyDiscount);
        this.rowDiscount = root.findViewById(R.id.rowDiscount);
        this.imgDiscountType = root.findViewById(R.id.imgDiscountType);
        this.tvDiscountType = root.findViewById(R.id.tvDiscountType);
        this.tvDiscountRequirement = root.findViewById(R.id.tvDiscountRequirement);
        this.tvDiscountStatus = root.findViewById(R.id.tvDiscountStatus);
        this.switchRouteAlerts = root.findViewById(R.id.switchRouteAlerts);
        this.rowChangePassword = root.findViewById(R.id.rowChangePassword);
        this.rowLogout = root.findViewById(R.id.rowLogout);

        imgAvatar.setClipToOutline(true); // makes the photo a circle

        // Personal details RecyclerView
        this.detailAdapter = new ProfileDetailAdapter(new ArrayList<>());
        rvProfileDetails.setLayoutManager(new LinearLayoutManager(activity));
        rvProfileDetails.setAdapter(detailAdapter);

        // Buttons and rows
        btnEditProfile.setOnClickListener(v -> open(EditProfileActivity.class));
        btnApplyDiscount.setOnClickListener(v -> open(DiscountActivity.class));
        rowDiscount.setOnClickListener(v -> open(DiscountActivity.class));
        rowChangePassword.setOnClickListener(v -> open(ChangePasswordActivity.class));
        rowLogout.setOnClickListener(v -> showLogoutDialog());
    }

    // Call from MainActivity.onResume() so changes from Edit profile / Discount show up
    public void refresh() {
        this.user = userManager.getLoggedInUser();
        if (user == null) {
            goToLogin();
            return;
        }

        // summary card
        tvProfileName.setText(user.getShortName());
        tvProfileEmail.setText(user.getEmail());
        tvAvatarInitials.setText(user.getInitials());
        showPhoto(user.getPhotoUri());

        // personal details list
        List<ProfileDetail> details = new ArrayList<>();
        details.add(new ProfileDetail(activity.getString(R.string.label_full_name), user.getFullName(), false));
        details.add(new ProfileDetail(activity.getString(R.string.label_email), user.getEmail(), true));
        details.add(new ProfileDetail(activity.getString(R.string.label_mobile),
                UserManager.formatMobile(user.getMobile()), true));
        detailAdapter.updateData(details);

        showDiscount();

        // route alerts switch (listener removed first so setChecked does not save again)
        switchRouteAlerts.setOnCheckedChangeListener(null);
        switchRouteAlerts.setChecked(userManager.isRouteAlertsOn(user.getUsername()));
        switchRouteAlerts.setOnCheckedChangeListener((buttonView, isChecked) ->
                userManager.setRouteAlertsOn(user.getUsername(), isChecked));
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
            // the photo is no longer accessible; fall back to initials
            imgAvatar.setVisibility(View.GONE);
        }
    }

    private void showDiscount() {
        String type = user.getDiscountType();
        boolean hasDiscount = !UserManager.DISCOUNT_NONE.equals(type);

        layoutDiscountApply.setVisibility(hasDiscount ? View.GONE : View.VISIBLE);
        layoutDiscountStatus.setVisibility(hasDiscount ? View.VISIBLE : View.GONE);
        tvFareChip.setText(R.string.profile_regular_fare);

        if (!hasDiscount) {
            return;
        }

        String typeLabel;
        if (UserManager.DISCOUNT_SENIOR.equals(type)) {
            typeLabel = activity.getString(R.string.discount_senior_full);
            imgDiscountType.setImageResource(R.drawable.ic_senior);
            tvDiscountRequirement.setText(R.string.discount_req_senior);
        } else if (UserManager.DISCOUNT_PWD.equals(type)) {
            typeLabel = activity.getString(R.string.discount_pwd);
            imgDiscountType.setImageResource(R.drawable.ic_pwd);
            tvDiscountRequirement.setText(R.string.discount_req_pwd);
        } else {
            typeLabel = activity.getString(R.string.discount_student);
            imgDiscountType.setImageResource(R.drawable.ic_school);
            tvDiscountRequirement.setText(R.string.discount_req_student);
        }
        tvDiscountType.setText(typeLabel);

        if (UserManager.STATUS_APPROVED.equals(user.getDiscountStatus())) {
            tvDiscountStatus.setText(R.string.profile_status_approved);
            tvDiscountStatus.setBackgroundResource(R.drawable.bg_chip_success);
            tvDiscountStatus.setTextColor(ContextCompat.getColor(activity, R.color.p2p_success));
            tvFareChip.setText(activity.getString(R.string.profile_discount_fare, typeLabel));
        } else {
            tvDiscountStatus.setText(R.string.profile_status_review);
            tvDiscountStatus.setBackgroundResource(R.drawable.bg_chip_warning);
            tvDiscountStatus.setTextColor(ContextCompat.getColor(activity, R.color.p2p_warning));
        }
    }

    private void showLogoutDialog() {
        View dialogView = LayoutInflater.from(activity).inflate(R.layout.dialog_logout, null);
        AlertDialog dialog = new MaterialAlertDialogBuilder(activity)
                .setView(dialogView)
                .create();

        dialogView.findViewById(R.id.btnConfirmLogout).setOnClickListener(v -> {
            dialog.dismiss();
            userManager.logout();
            goToLogin();
        });
        dialogView.findViewById(R.id.btnCancelLogout).setOnClickListener(v -> dialog.dismiss());

        dialog.show();
        if (dialog.getWindow() != null) {
            // let the rounded bg_dialog corners show
            dialog.getWindow().setBackgroundDrawable(new ColorDrawable(Color.TRANSPARENT));
        }
    }

    private void open(Class<?> screen) {
        activity.startActivity(new Intent(activity, screen));
    }

    private void goToLogin() {
        Intent intent = new Intent(activity, LoginActivity.class);
        intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
        activity.startActivity(intent);
        activity.finish();
    }
}
