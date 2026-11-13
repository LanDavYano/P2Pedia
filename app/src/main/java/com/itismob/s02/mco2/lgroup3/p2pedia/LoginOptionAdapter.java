package com.itismob.s02.mco2.lgroup3.p2pedia;

import android.content.Intent;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import java.util.List;

/*
 * Shows the "Continue with Google / Facebook / Apple" rows.
 * Tapping a row opens ConnectingActivity for that provider.
 */
public class LoginOptionAdapter extends RecyclerView.Adapter<LoginOptionAdapter.OptionViewHolder> {

    private List<LoginOption> optionList;

    public LoginOptionAdapter(List<LoginOption> optionList) {
        this.optionList = optionList;
    }

    @NonNull
    @Override
    public OptionViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_login_option, parent, false);
        return new OptionViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull OptionViewHolder holder, int position) {
        LoginOption option = optionList.get(position);
        holder.tvOptionBadge.setText(option.getBadgeLetter());
        holder.tvOptionLabel.setText(holder.itemView.getContext()
                .getString(R.string.social_continue_with, option.getProviderName()));

        holder.itemView.setOnClickListener(v -> {
            Intent intent = new Intent(v.getContext(), ConnectingActivity.class);
            intent.putExtra(ConnectingActivity.PROVIDER_KEY, option.getProviderName());
            intent.putExtra(ConnectingActivity.LETTER_KEY, option.getBadgeLetter());
            intent.putExtra(ConnectingActivity.DOMAIN_KEY, option.getDomain());
            v.getContext().startActivity(intent);
        });
    }

    @Override
    public int getItemCount() {
        return optionList != null ? optionList.size() : 0;
    }

    public static class OptionViewHolder extends RecyclerView.ViewHolder {
        TextView tvOptionBadge;
        TextView tvOptionLabel;

        public OptionViewHolder(@NonNull View itemView) {
            super(itemView);
            tvOptionBadge = itemView.findViewById(R.id.tvOptionBadge);
            tvOptionLabel = itemView.findViewById(R.id.tvOptionLabel);
        }
    }
}
