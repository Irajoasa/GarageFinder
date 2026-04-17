package edu.unai.garagefinder.admin;

import android.app.AlertDialog;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.android.volley.Request;
import com.android.volley.toolbox.StringRequest;

import org.json.JSONArray;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.List;

import edu.unai.garagefinder.R;
import edu.unai.garagefinder.adapter.BookingAdapter;
import edu.unai.garagefinder.api.ApiClient;
import edu.unai.garagefinder.api.JsonBodyRequest;
import edu.unai.garagefinder.model.Booking;
import edu.unai.garagefinder.util.Constants;

public class AdminBookingsFragment extends Fragment {

    private RecyclerView recycler;
    private BookingAdapter adapter;
    private ProgressBar progress;
    private TextView empty;

    public static AdminBookingsFragment newInstance() {
        return new AdminBookingsFragment();
    }

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        View v = inflater.inflate(R.layout.fragment_bookings, container, false);
        recycler = v.findViewById(R.id.recycler);
        progress = v.findViewById(R.id.progress);
        empty = v.findViewById(R.id.empty);
        empty.setText("No bookings found");

        recycler.setLayoutManager(new LinearLayoutManager(requireContext()));
        adapter = new BookingAdapter(new ArrayList<>(), true, new BookingAdapter.ActionListener() {
            @Override public void onCancel(Booking b) { confirm("Cancel booking?", () -> setStatus(b, Constants.STATUS_CANCELLED)); }
            @Override public void onConfirm(Booking b) { confirm("Confirm booking?", () -> setStatus(b, Constants.STATUS_CONFIRMED)); }
        });
        recycler.setAdapter(adapter);
        return v;
    }

    @Override
    public void onResume() {
        super.onResume();
        load();
    }

    private void load() {
        String url = Constants.EP_BOOKINGS + "?all=1";
        progress.setVisibility(View.VISIBLE);
        empty.setVisibility(View.GONE);
        StringRequest req = new StringRequest(Request.Method.GET, url,
                body -> {
                    progress.setVisibility(View.GONE);
                    try {
                        JSONObject resp = new JSONObject(body);
                        if (!resp.optBoolean("success", false)) {
                            Toast.makeText(requireContext(),
                                    resp.optString("message", "Failed"),
                                    Toast.LENGTH_SHORT).show();
                            return;
                        }
                        JSONArray arr = resp.optJSONArray("bookings");
                        List<Booking> list = new ArrayList<>();
                        if (arr != null) {
                            for (int i = 0; i < arr.length(); i++) {
                                list.add(Booking.fromJson(arr.getJSONObject(i)));
                            }
                        }
                        adapter.replace(list);
                        empty.setVisibility(list.isEmpty() ? View.VISIBLE : View.GONE);
                    } catch (Exception e) {
                        Toast.makeText(requireContext(), "Parse error", Toast.LENGTH_SHORT).show();
                    }
                },
                err -> {
                    progress.setVisibility(View.GONE);
                    Toast.makeText(requireContext(), "Network error", Toast.LENGTH_SHORT).show();
                });
        ApiClient.getInstance(requireContext()).add(req);
    }

    private void setStatus(Booking b, String status) {
        JSONObject body = new JSONObject();
        try {
            body.put("id", b.id);
            body.put("status", status);
        } catch (Exception e) { return; }
        JsonBodyRequest req = new JsonBodyRequest(Request.Method.PUT,
                Constants.EP_BOOKINGS, body,
                resp -> {
                    if (resp.optBoolean("success", false)) {
                        Toast.makeText(requireContext(), "Updated", Toast.LENGTH_SHORT).show();
                        load();
                    } else {
                        Toast.makeText(requireContext(),
                                resp.optString("message", "Failed"),
                                Toast.LENGTH_SHORT).show();
                    }
                },
                err -> Toast.makeText(requireContext(), "Network error", Toast.LENGTH_SHORT).show());
        ApiClient.getInstance(requireContext()).add(req);
    }

    private void confirm(String message, Runnable onYes) {
        new AlertDialog.Builder(requireContext())
                .setTitle("Confirm")
                .setMessage(message)
                .setPositiveButton("Yes", (d, w) -> onYes.run())
                .setNegativeButton("No", null)
                .show();
    }
}
