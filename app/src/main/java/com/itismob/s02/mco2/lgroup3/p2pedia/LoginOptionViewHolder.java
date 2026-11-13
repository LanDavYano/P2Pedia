package com.itismob.s02.mco2.lgroup3.p2pedia;

import android.view.View;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

/*
 * ViewHolder for one "Continue with ..." row (item_login_option.xml).
 */
public class LoginOptionViewHolder extends RecyclerView.ViewHolder {
    // Views from item_login_option.xml
    private TextView tvOptionBadge;
    private TextView tvOptionLabel;

    public LoginOptionViewHolder(@NonNull View itemView) {
        super(itemView);

        this.tvOptionBadge = itemView.findViewById(R.id.tvOptionBadge);
        this.tvOptionLabel = itemView.findViewById(R.id.tvOptionLabel);
    }

    public void bindData(LoginOption option) {
        this.tvOptionBadge.setText(option.getBadgeLetter());
        this.tvOptionLabel.setText(itemView.getContext()
                .getString(R.string.social_continue_with, option.getProviderName()));
    }
}
