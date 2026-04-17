package edu.unai.garagefinder.adapter;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.RecyclerView;

import java.util.ArrayList;
import java.util.List;

import edu.unai.garagefinder.R;
import edu.unai.garagefinder.model.Booking;
import edu.unai.garagefinder.util.Constants;
import edu.unai.garagefinder.util.CurrencyUtils;
import edu.unai.garagefinder.util.DateUtils;

public class BookingAdapter extends RecyclerView.Adapter<BookingAdapter.VH> {

    public interface ActionListener {
        void onCancel(Booking b);
        void onConfirm(Booking b);
    }

    private final List<Booking> items;
    private final boolean adminMode;
    private final ActionListener listener;

    public BookingAdapter(List<Booking> items, boolean adminMode, ActionListener listener) {
        this.items = items != null ? items : new ArrayList<>();
        this.adminMode = adminMode;
        this.listener = listener;
    }

    public void replace(List<Booking> newItems) {
        items.clear();
        if (newItems != null) items.addAll(newItems);
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public VH onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View v = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_booking, parent, false);
        return new VH(v);
    }

    @Override
    public void onBindViewHolder(@NonNull VH h, int position) {
        Booking b = items.get(position);
        h.location.setText(b.locationName);
        h.address.setText(b.locationAddress);
        h.dates.setText(DateUtils.formatDate(b.startDate) + "  →  " + DateUtils.formatDate(b.endDate));
        h.vehicle.setText(b.vehicleType + " • " + b.vehiclePlate);
        h.total.setText(CurrencyUtils.format(b.totalPrice));
        h.status.setText(b.status.toUpperCase());

        int bg;
        switch (b.status == null ? "" : b.status.toLowerCase()) {
            case Constants.STATUS_CONFIRMED: bg = R.drawable.bg_status_confirmed; break;
            case Constants.STATUS_COMPLETED: bg = R.drawable.bg_status_completed; break;
            case Constants.STATUS_CANCELLED: bg = R.drawable.bg_status_cancelled; break;
            default: bg = R.drawable.bg_status_pending; break;
        }
        h.status.setBackground(ContextCompat.getDrawable(h.itemView.getContext(), bg));

        if (adminMode) {
            h.user.setVisibility(View.VISIBLE);
            h.user.setText(b.userName + " (" + b.userEmail + ")");
        } else {
            h.user.setVisibility(View.GONE);
        }

        // Action buttons
        boolean pending = Constants.STATUS_PENDING.equalsIgnoreCase(b.status);
        if (adminMode) {
            h.btnConfirm.setVisibility(pending ? View.VISIBLE : View.GONE);
            h.btnCancel.setVisibility(pending ? View.VISIBLE : View.GONE);
        } else {
            h.btnConfirm.setVisibility(View.GONE);
            h.btnCancel.setVisibility(pending ? View.VISIBLE : View.GONE);
        }
        h.btnCancel.setOnClickListener(v -> {
            if (listener != null) listener.onCancel(b);
        });
        h.btnConfirm.setOnClickListener(v -> {
            if (listener != null) listener.onConfirm(b);
        });
    }

    @Override
    public int getItemCount() {
        return items.size();
    }

    static class VH extends RecyclerView.ViewHolder {
        final TextView location, address, dates, vehicle, total, status, user;
        final Button btnCancel, btnConfirm;
        VH(@NonNull View v) {
            super(v);
            location = v.findViewById(R.id.location);
            address = v.findViewById(R.id.address);
            dates = v.findViewById(R.id.dates);
            vehicle = v.findViewById(R.id.vehicle);
            total = v.findViewById(R.id.total);
            status = v.findViewById(R.id.status);
            user = v.findViewById(R.id.user);
            btnCancel = v.findViewById(R.id.btn_cancel);
            btnConfirm = v.findViewById(R.id.btn_confirm);
        }
    }
}
