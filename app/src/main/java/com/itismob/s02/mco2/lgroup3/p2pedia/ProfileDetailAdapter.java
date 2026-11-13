package com.itismob.s02.mco2.lgroup3.p2pedia;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import java.util.ArrayList;

/*
 * Adapter for the "Personal details" rows (Full name, Email, Mobile number) on the Profile screen.
 */
public class ProfileDetailAdapter extends RecyclerView.Adapter<ProfileDetailViewHolder> {
    private ArrayList<ProfileDetail> data;

    public ProfileDetailAdapter(ArrayList<ProfileDetail> data) {
        this.data = data;
    }

    // Replaces the rows, e.g. after the user edits their profile
    public void updateData(ArrayList<ProfileDetail> newData) {
        this.data = newData;
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public ProfileDetailViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        LayoutInflater inflater = LayoutInflater.from(parent.getContext());
        View view = inflater.inflate(R.layout.item_profile_detail, parent, false);
        return new ProfileDetailViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull ProfileDetailViewHolder holder, int position) {
        boolean isLastRow = position == getItemCount() - 1;
        holder.bindData(this.data.get(position), isLastRow);
    }

    @Override
    public int getItemCount() {
        return this.data.size();
    }
}
