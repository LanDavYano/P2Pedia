package com.itismob.s02.mco2.lgroup3.p2pedia;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import java.util.List;

public class RouteAdapter extends RecyclerView.Adapter<RouteAdapter.RouteViewHolder> {

    public interface OnRouteClickListener {
        void onRouteClick(RouteItem routeItem);
    }

    private List<RouteItem> routeList;
    private final OnRouteClickListener listener;

    public RouteAdapter(List<RouteItem> routeList, OnRouteClickListener listener) {
        this.routeList = routeList;
        this.listener = listener;
    }

    public void updateData(List<RouteItem> newRouteList) {
        this.routeList = newRouteList;
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public RouteViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_route_card, parent, false);
        return new RouteViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull RouteViewHolder holder, int position) {
        RouteItem item = routeList.get(position);
        holder.tvRouteName.setText(item.getRouteName());
        holder.tvRouteCost.setText(item.getRouteCost());
        holder.tvRouteEta.setText(item.getEta());
        holder.tvRouteNextTrip.setText(item.getNextTrip());

        holder.itemView.setOnClickListener(v -> {
            if (listener != null) {
                listener.onRouteClick(item);
            }
        });
    }

    @Override
    public int getItemCount() {
        return routeList != null ? routeList.size() : 0;
    }

    public static class RouteViewHolder extends RecyclerView.ViewHolder {
        TextView tvRouteName;
        TextView tvRouteCost;
        TextView tvRouteEta;
        TextView tvRouteNextTrip;

        public RouteViewHolder(@NonNull View itemView) {
            super(itemView);
            tvRouteName = itemView.findViewById(R.id.tvRouteName);
            tvRouteCost = itemView.findViewById(R.id.tvRouteCost);
            tvRouteEta = itemView.findViewById(R.id.tvRouteEta);
            tvRouteNextTrip = itemView.findViewById(R.id.tvRouteNextTrip);
        }
    }
}
