package com.itismob.s02.mco2.lgroup3.p2pedia;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import java.util.List;

public class SavedRouteAdapter extends RecyclerView.Adapter<SavedRouteAdapter.SavedRouteViewHolder> {

    public interface OnSavedRouteClickListener {
        void onSavedRouteClick(RouteItem routeItem);
    }

    private List<RouteItem> savedRoutes;
    private final OnSavedRouteClickListener listener;

    public SavedRouteAdapter(List<RouteItem> savedRoutes, OnSavedRouteClickListener listener) {
        this.savedRoutes = savedRoutes;
        this.listener = listener;
    }

    public void updateData(List<RouteItem> newRoutes) {
        this.savedRoutes = newRoutes;
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public SavedRouteViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_saved_route_card, parent, false);
        return new SavedRouteViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull SavedRouteViewHolder holder, int position) {
        RouteItem item = savedRoutes.get(position);
        holder.tvRouteName.setText(item.getRouteName().replace(" to ", " → "));
        holder.tvNextTrip.setText(item.getNextTrip());
        holder.tvFare.setText(item.getRouteCost());

        holder.itemView.setOnClickListener(v -> {
            if (listener != null) {
                listener.onSavedRouteClick(item);
            }
        });
    }

    @Override
    public int getItemCount() {
        return savedRoutes != null ? savedRoutes.size() : 0;
    }

    public static class SavedRouteViewHolder extends RecyclerView.ViewHolder {
        TextView tvRouteName;
        TextView tvNextTrip;
        TextView tvFare;

        public SavedRouteViewHolder(@NonNull View itemView) {
            super(itemView);
            tvRouteName = itemView.findViewById(R.id.tvSavedRouteName);
            tvNextTrip = itemView.findViewById(R.id.tvSavedNextTrip);
            tvFare = itemView.findViewById(R.id.tvSavedFare);
        }
    }
}