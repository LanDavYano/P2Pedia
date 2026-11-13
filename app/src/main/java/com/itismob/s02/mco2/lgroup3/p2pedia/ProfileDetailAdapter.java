package com.itismob.s02.mco2.lgroup3.p2pedia;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import java.util.List;

/*
 * Shows the "Personal details" rows (Full name, Email, Mobile number) on the Profile screen.
 */
public class ProfileDetailAdapter extends RecyclerView.Adapter<ProfileDetailAdapter.DetailViewHolder> {

    private List<ProfileDetail> detailList;

    public ProfileDetailAdapter(List<ProfileDetail> detailList) {
        this.detailList = detailList;
    }

    public void updateData(List<ProfileDetail> newDetailList) {
        this.detailList = newDetailList;
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public DetailViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_profile_detail, parent, false);
        return new DetailViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull DetailViewHolder holder, int position) {
        ProfileDetail detail = detailList.get(position);
        holder.tvDetailLabel.setText(detail.getLabel());
        holder.tvDetailValue.setText(detail.getValue());
        holder.imgDetailVerified.setVisibility(detail.isVerified() ? View.VISIBLE : View.GONE);

        // no divider under the last row
        boolean isLast = position == getItemCount() - 1;
        holder.viewDetailDivider.setVisibility(isLast ? View.GONE : View.VISIBLE);
    }

    @Override
    public int getItemCount() {
        return detailList != null ? detailList.size() : 0;
    }

    public static class DetailViewHolder extends RecyclerView.ViewHolder {
        TextView tvDetailLabel;
        TextView tvDetailValue;
        ImageView imgDetailVerified;
        View viewDetailDivider;

        public DetailViewHolder(@NonNull View itemView) {
            super(itemView);
            tvDetailLabel = itemView.findViewById(R.id.tvDetailLabel);
            tvDetailValue = itemView.findViewById(R.id.tvDetailValue);
            imgDetailVerified = itemView.findViewById(R.id.imgDetailVerified);
            viewDetailDivider = itemView.findViewById(R.id.viewDetailDivider);
        }
    }
}
