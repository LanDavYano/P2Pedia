package com.itismob.s02.mco2.lgroup3.p2pedia;

import android.content.Intent;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import java.util.ArrayList;

/*
 * Adapter for the "Continue with Google / Facebook / Apple" rows.
 * Tapping a row opens ConnectingActivity for that provider.
 */
public class LoginOptionAdapter extends RecyclerView.Adapter<LoginOptionViewHolder> {
    private ArrayList<LoginOption> data;

    public LoginOptionAdapter(ArrayList<LoginOption> data) {
        this.data = data;
    }

    @NonNull
    @Override
    public LoginOptionViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        LayoutInflater inflater = LayoutInflater.from(parent.getContext());
        View view = inflater.inflate(R.layout.item_login_option, parent, false);
        return new LoginOptionViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull LoginOptionViewHolder holder, int position) {
        LoginOption option = this.data.get(position);
        holder.bindData(option);

        // When a row is tapped, open the connecting screen and pass that provider's information
        holder.itemView.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View view) {
                Intent intent = new Intent(view.getContext(), ConnectingActivity.class);
                intent.putExtra(ConnectingActivity.PROVIDER_KEY, option.getProviderName());
                intent.putExtra(ConnectingActivity.LETTER_KEY, option.getBadgeLetter());
                intent.putExtra(ConnectingActivity.DOMAIN_KEY, option.getDomain());
                view.getContext().startActivity(intent);
            }
        });
    }

    @Override
    public int getItemCount() {
        return this.data.size();
    }
}
