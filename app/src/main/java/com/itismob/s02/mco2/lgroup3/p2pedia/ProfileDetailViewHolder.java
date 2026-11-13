package com.itismob.s02.mco2.lgroup3.p2pedia;

import android.view.View;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

/*
 * ViewHolder for one row under "Personal details" (item_profile_detail.xml).
 */
public class ProfileDetailViewHolder extends RecyclerView.ViewHolder {
    // Views from item_profile_detail.xml
    private TextView tvDetailLabel;
    private TextView tvDetailValue;
    private ImageView imgDetailVerified;
    private View viewDetailDivider;

    public ProfileDetailViewHolder(@NonNull View itemView) {
        super(itemView);

        this.tvDetailLabel = itemView.findViewById(R.id.tvDetailLabel);
        this.tvDetailValue = itemView.findViewById(R.id.tvDetailValue);
        this.imgDetailVerified = itemView.findViewById(R.id.imgDetailVerified);
        this.viewDetailDivider = itemView.findViewById(R.id.viewDetailDivider);
    }

    public void bindData(ProfileDetail detail, boolean isLastRow) {
        this.tvDetailLabel.setText(detail.getLabel());
        this.tvDetailValue.setText(detail.getValue());

        // green check only for verified details (email, mobile)
        this.imgDetailVerified.setVisibility(detail.isVerified() ? View.VISIBLE : View.GONE);

        // no divider under the last row
        this.viewDetailDivider.setVisibility(isLastRow ? View.GONE : View.VISIBLE);
    }
}
