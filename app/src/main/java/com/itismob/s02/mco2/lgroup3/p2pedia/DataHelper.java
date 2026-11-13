package com.itismob.s02.mco2.lgroup3.p2pedia;

import android.content.Context;

import java.util.ArrayList;

/*
 * Prepares the data shown in the RecyclerViews of the Log-in and Profile screens.
 *
 * To load the data, declare an ArrayList and assign it, for example:
 *       this.optionList = DataHelper.loadLoginOptions();
 */
public class DataHelper {

    // Choices on the "Other ways to log in" screen
    public static ArrayList<LoginOption> loadLoginOptions() {
        ArrayList<LoginOption> data = new ArrayList<>();
        data.add(new LoginOption("Google", "G", "accounts.google.com"));
        data.add(new LoginOption("Facebook", "f", "facebook.com"));
        data.add(new LoginOption("Apple", "A", "appleid.apple.com"));
        return data;
    }

    // Rows under "Personal details" on the Profile screen, made from the logged-in user
    public static ArrayList<ProfileDetail> loadProfileDetails(Context context, User user) {
        ArrayList<ProfileDetail> data = new ArrayList<>();
        data.add(new ProfileDetail(
                context.getString(R.string.label_full_name),
                user.getFullName(),
                false));
        data.add(new ProfileDetail(
                context.getString(R.string.label_email),
                user.getEmail(),
                true));
        data.add(new ProfileDetail(
                context.getString(R.string.label_mobile),
                UserManager.formatMobile(user.getMobile()),
                true));
        return data;
    }
}
