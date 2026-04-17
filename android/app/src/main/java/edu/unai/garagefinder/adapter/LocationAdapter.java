package edu.unai.garagefinder.adapter;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.bumptech.glide.Glide;

import java.util.ArrayList;
import java.util.List;

import edu.unai.garagefinder.R;
import edu.unai.garagefinder.model.StorageLocation;
import edu.unai.garagefinder.util.Constants;
import edu.unai.garagefinder.util.CurrencyUtils;

public class LocationAdapter extends RecyclerView.Adapter<LocationAdapter.VH> {

    public interface OnLocationClick {
        void onClick(StorageLocation location);
    }

    private final List<StorageLocation> items;
    private final OnLocationClick listener;

    public LocationAdapter(List<StorageLocation> items, OnLocationClick listener) {
        this.items = items != null ? items : new ArrayList<>();
        this.listener = listener;
    }

    public void replace(List<StorageLocation> newItems) {
        items.clear();
        if (newItems != null) items.addAll(newItems);
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public VH onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View v = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_location, parent, false);
        return new VH(v);
    }

    @Override
    public void onBindViewHolder(@NonNull VH h, int position) {
        StorageLocation l = items.get(position);
        h.name.setText(l.name);
        h.address.setText(l.address);
        h.price.setText(CurrencyUtils.format(l.pricePerDay) + " / day");
        h.slots.setText(h.itemView.getContext().getString(R.string.available_slots)
                + ": " + l.availableSlots + " / " + l.totalSlots);

        String uri = l.imageUri;
        if (uri != null && !uri.isEmpty()) {
            String full = uri.startsWith("http") ? uri : (Constants.BASE_URL + uri);
            Glide.with(h.image).load(full).centerCrop().into(h.image);
        } else {
            h.image.setImageResource(R.drawable.ic_launcher_foreground);
        }

        h.itemView.setOnClickListener(v -> {
            if (listener != null) listener.onClick(l);
        });
    }

    @Override
    public int getItemCount() {
        return items.size();
    }

    static class VH extends RecyclerView.ViewHolder {
        final ImageView image;
        final TextView name, address, price, slots;
        VH(@NonNull View v) {
            super(v);
            image = v.findViewById(R.id.image);
            name = v.findViewById(R.id.name);
            address = v.findViewById(R.id.address);
            price = v.findViewById(R.id.price);
            slots = v.findViewById(R.id.slots);
        }
    }
}
