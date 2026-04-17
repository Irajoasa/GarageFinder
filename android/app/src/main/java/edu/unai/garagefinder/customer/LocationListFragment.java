package edu.unai.garagefinder.customer;

import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.EditText;
import android.widget.ImageButton;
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
import edu.unai.garagefinder.admin.LocationFormActivity;
import edu.unai.garagefinder.adapter.LocationAdapter;
import edu.unai.garagefinder.api.ApiClient;
import edu.unai.garagefinder.model.StorageLocation;
import edu.unai.garagefinder.util.Constants;
import edu.unai.garagefinder.util.SessionManager;

public class LocationListFragment extends Fragment {
    private static final String ARG_ADMIN = "is_admin";

    private boolean isAdmin;
    private RecyclerView recycler;
    private LocationAdapter adapter;
    private ProgressBar progress;
    private TextView empty;
    private EditText searchInput, minPriceInput, maxPriceInput;

    public static LocationListFragment newInstance(boolean isAdmin) {
        LocationListFragment f = new LocationListFragment();
        Bundle b = new Bundle();
        b.putBoolean(ARG_ADMIN, isAdmin);
        f.setArguments(b);
        return f;
    }

    @Override
    public void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        isAdmin = getArguments() != null && getArguments().getBoolean(ARG_ADMIN);
    }

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        View v = inflater.inflate(R.layout.fragment_location_list, container, false);
        recycler = v.findViewById(R.id.recycler);
        progress = v.findViewById(R.id.progress);
        empty = v.findViewById(R.id.empty);
        searchInput = v.findViewById(R.id.input_search);
        minPriceInput = v.findViewById(R.id.input_min_price);
        maxPriceInput = v.findViewById(R.id.input_max_price);

        recycler.setLayoutManager(new LinearLayoutManager(requireContext()));
        adapter = new LocationAdapter(new ArrayList<>(), location -> {
            Intent i = new Intent(requireContext(), LocationDetailActivity.class);
            i.putExtra(LocationDetailActivity.EXTRA_LOCATION_ID, location.id);
            i.putExtra(LocationDetailActivity.EXTRA_IS_ADMIN, isAdmin);
            startActivity(i);
        });
        recycler.setAdapter(adapter);

        ImageButton filterBtn = v.findViewById(R.id.btn_filter);
        filterBtn.setOnClickListener(b -> loadLocations());
        ImageButton resetBtn = v.findViewById(R.id.btn_reset);
        resetBtn.setOnClickListener(b -> {
            searchInput.setText("");
            minPriceInput.setText("");
            maxPriceInput.setText("");
            loadLocations();
        });

        View addFab = v.findViewById(R.id.fab_add);
        SessionManager session = new SessionManager(requireContext());
        addFab.setVisibility(session.isAdmin() ? View.VISIBLE : View.GONE);
        addFab.setOnClickListener(b -> startActivity(
                new Intent(requireContext(), LocationFormActivity.class)));

        return v;
    }

    @Override
    public void onResume() {
        super.onResume();
        loadLocations();
    }

    private void loadLocations() {
        String search = searchInput.getText().toString().trim();
        String minPrice = minPriceInput.getText().toString().trim();
        String maxPrice = maxPriceInput.getText().toString().trim();

        Uri.Builder b = Uri.parse(Constants.EP_LOCATIONS).buildUpon();
        if (!search.isEmpty()) b.appendQueryParameter("search", search);
        if (!minPrice.isEmpty()) b.appendQueryParameter("min_price", minPrice);
        if (!maxPrice.isEmpty()) b.appendQueryParameter("max_price", maxPrice);
        String url = b.build().toString();

        progress.setVisibility(View.VISIBLE);
        empty.setVisibility(View.GONE);
        StringRequest req = new StringRequest(Request.Method.GET, url,
                respStr -> {
                    progress.setVisibility(View.GONE);
                    try {
                        JSONObject resp = new JSONObject(respStr);
                        if (!resp.optBoolean("success", false)) {
                            Toast.makeText(requireContext(),
                                    resp.optString("message", "Failed"),
                                    Toast.LENGTH_SHORT).show();
                            return;
                        }
                        JSONArray arr = resp.optJSONArray("locations");
                        List<StorageLocation> list = new ArrayList<>();
                        if (arr != null) {
                            for (int i = 0; i < arr.length(); i++) {
                                list.add(StorageLocation.fromJson(arr.getJSONObject(i)));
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
}
