package com.itismob.s02.mco2.lgroup3.p2pedia;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import java.util.List;

public class CardAdapter extends RecyclerView.Adapter<CardAdapter.CardViewHolder> {

    public interface OnCardClickListener {
        void onCardClick(CardItem item);
    }

    private List<CardItem> cardList;
    private final OnCardClickListener listener;

    public CardAdapter(List<CardItem> cardList, OnCardClickListener listener) {
        this.cardList = cardList;
        this.listener = listener;
    }

    public void updateData(List<CardItem> newCardList) {
        this.cardList = newCardList;
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public CardViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_card, parent, false);
        return new CardViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull CardViewHolder holder, int position) {
        CardItem item = cardList.get(position);
        holder.tvCardTitle.setText(item.getTitle());
        holder.itemView.setOnClickListener(v -> {
            if (listener != null) {
                listener.onCardClick(item);
            }
        });
    }

    @Override
    public int getItemCount() {
        return cardList != null ? cardList.size() : 0;
    }

    public static class CardViewHolder extends RecyclerView.ViewHolder {
        TextView tvCardTitle;

        public CardViewHolder(@NonNull View itemView) {
            super(itemView);
            tvCardTitle = itemView.findViewById(R.id.tvCardTitle);
        }
    }
}
