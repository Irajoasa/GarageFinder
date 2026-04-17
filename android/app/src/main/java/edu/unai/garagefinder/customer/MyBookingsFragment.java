package edu.unai.garagefinder.customer;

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
import edu.unai.garagefinder.model.User;
import edu.unai.garagefinder.util.Constants;
import edu.unai.garagefinder.util.SessionManager;

public class MyBookingsFragment extends Fragment {

    private RecyclerView recycler;
    private BookingAdapter adapter;
    private ProgressBar progress;
    private TextView empty;
    private User user;

    public static MyBookingsFragment newInstance() {
        return new MyBookingsFragment();
    }

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        View v = inflater.inflate(R.layout.fragment_bookings, container, false);
        recycler = v.findViewById(R.id.recycler);
        progress = v.findViewById(R.id.progress);
        empty = v.findViewById(R.id.empty);
        empty.setText("No bookings yet");

        recycler.setLayoutManager(new LinearLayoutManager(requireContext()));
        adapter = new BookingAdapter(new ArrayList<>(), false, new BookingAdapter.ActionListener() {
            @Override public void onCancel(Booking b) { confirmCancel(b); }
            @Override public void onConfirm(Booking b) { /* not used for customer */ }
        });
        recycler.setAdapter(adapter);

        user = new SessionManager(requireContext()).getUser();
        return v;
    }

    @Override
    public void onResume() {
        super.onResume();
        load();
    }

    private void load() {
        if (user == null) return;
        String url = Constants.EP_BOOKINGS + "?user_id=" + user.id;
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

    private void confirmCancel(Booking b) {
        new AlertDialog.Builder(requireContext())
                .setTitle("Cancel booking")
                .setMessage("Are you sure you want to cancel this booking?")
                .setPositiveButton("Yes", (d, w) -> doCancel(b))
                .setNegativeButton("No", null)
                .show();
    }

    private void doCancel(Booking b) {
        String url = Constants.EP_BOOKINGS + "?id=" + b.id + "&user_id=" + user.id;
        JsonBodyRequest req = new JsonBodyRequest(Request.Method.DELETE, url, null,
                resp -> {
                    if (resp.optBoolean("success", false)) {
                        Toast.makeText(requireContext(), "Cancelled", Toast.LENGTH_SHORT).show();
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
}
