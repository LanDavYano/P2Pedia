package com.itismob.s02.mco2.lgroup3.p2pedia;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageButton;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import java.util.List;

public class AdvisoryAdapter extends RecyclerView.Adapter<AdvisoryAdapter.AdvisoryViewHolder> {

    public interface OnAdvisoryActionListener {
        void onAdvisoryClick(AdvisoryItem item);
        void onDismissAdvisory(int position);
    }

    private final List<AdvisoryItem> advisories;
    private final OnAdvisoryActionListener listener;

    public AdvisoryAdapter(List<AdvisoryItem> advisories, OnAdvisoryActionListener listener) {
        this.advisories = advisories;
        this.listener = listener;
    }

    @NonNull
    @Override
    public AdvisoryViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_advisory_card, parent, false);

        int parentWidth = parent.getMeasuredWidth();
        if (parentWidth > 0) {
            ViewGroup.LayoutParams params = view.getLayoutParams();
            params.width = (int) (parentWidth * 0.88f);
            view.setLayoutParams(params);
        }

        return new AdvisoryViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull AdvisoryViewHolder holder, int position) {
        AdvisoryItem item = advisories.get(position);
        holder.tvSource.setText(item.getSource());
        holder.tvTime.setText(item.getTimestamp());
        holder.tvTitle.setText(item.getTitle());

        holder.itemView.setOnClickListener(v -> {
            if (listener != null) {
                listener.onAdvisoryClick(item);
            }
        });

        holder.btnDismiss.setOnClickListener(v -> {
            int pos = holder.getBindingAdapterPosition();
            if (listener != null && pos != RecyclerView.NO_POSITION) {
                listener.onDismissAdvisory(pos);
            }
        });
    }

    @Override
    public int getItemCount() {
        return advisories.size();
    }

    public static class AdvisoryViewHolder extends RecyclerView.ViewHolder {
        TextView tvSource;
        TextView tvTime;
        TextView tvTitle;
        ImageButton btnDismiss;

        public AdvisoryViewHolder(@NonNull View itemView) {
            super(itemView);
            tvSource = itemView.findViewById(R.id.tvAdvisorySource);
            tvTime = itemView.findViewById(R.id.tvAdvisoryTime);
            tvTitle = itemView.findViewById(R.id.tvAdvisoryTitle);
            btnDismiss = itemView.findViewById(R.id.btnDismissAdvisory);
        }
    }
}