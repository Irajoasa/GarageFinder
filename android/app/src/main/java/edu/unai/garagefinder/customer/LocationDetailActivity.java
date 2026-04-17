package edu.unai.garagefinder.customer;

import android.app.AlertDialog;
import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.Button;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.widget.Toolbar;

import com.android.volley.Request;
import com.android.volley.toolbox.StringRequest;
import com.bumptech.glide.Glide;

import org.json.JSONObject;

import edu.unai.garagefinder.R;
import edu.unai.garagefinder.admin.LocationFormActivity;
import edu.unai.garagefinder.api.ApiClient;
import edu.unai.garagefinder.api.JsonBodyRequest;
import edu.unai.garagefinder.model.StorageLocation;
import edu.unai.garagefinder.util.Constants;
import edu.unai.garagefinder.util.CurrencyUtils;
import edu.unai.garagefinder.util.SessionManager;

public class LocationDetailActivity extends AppCompatActivity {
    public static final String EXTRA_LOCATION_ID = "location_id";
    public static final String EXTRA_IS_ADMIN    = "is_admin";

    private int locationId;
    private StorageLocation currentLocation;
    private TextView name, address, price, slots, description;
    private ImageView image;
    private Button bookBtn, editBtn, deleteBtn;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_location_detail);

        Toolbar toolbar = findViewById(R.id.toolbar);
        setSupportActionBar(toolbar);
        getSupportActionBar().setDisplayHomeAsUpEnabled(true);
        toolbar.setNavigationOnClickListener(v -> finish());

        locationId = getIntent().getIntExtra(EXTRA_LOCATION_ID, 0);
        boolean isAdmin = new SessionManager(this).isAdmin();

        name = findViewById(R.id.name);
        address = findViewById(R.id.address);
        price = findViewById(R.id.price);
        slots = findViewById(R.id.slots);
        description = findViewById(R.id.description);
        image = findViewById(R.id.image);
        bookBtn = findViewById(R.id.btn_book);
        editBtn = findViewById(R.id.btn_edit);
        deleteBtn = findViewById(R.id.btn_delete);

        bookBtn.setVisibility(isAdmin ? View.GONE : View.VISIBLE);
        editBtn.setVisibility(isAdmin ? View.VISIBLE : View.GONE);
        deleteBtn.setVisibility(isAdmin ? View.VISIBLE : View.GONE);

        bookBtn.setOnClickListener(v -> {
            if (currentLocation == null) return;
            Intent i = new Intent(this, BookingActivity.class);
            i.putExtra(BookingActivity.EXTRA_LOCATION_ID, currentLocation.id);
            i.putExtra(BookingActivity.EXTRA_LOCATION_NAME, currentLocation.name);
            i.putExtra(BookingActivity.EXTRA_PRICE_PER_DAY, currentLocation.pricePerDay);
            startActivity(i);
        });
        editBtn.setOnClickListener(v -> {
            Intent i = new Intent(this, LocationFormActivity.class);
            i.putExtra(LocationFormActivity.EXTRA_LOCATION_ID, locationId);
            startActivity(i);
        });
        deleteBtn.setOnClickListener(v -> confirmDelete());
    }

    @Override
    protected void onResume() {
        super.onResume();
        loadDetail();
    }

    private void loadDetail() {
        String url = Constants.EP_LOCATIONS + "?id=" + locationId;
        StringRequest req = new StringRequest(Request.Method.GET, url,
                body -> {
                    try {
                        JSONObject resp = new JSONObject(body);
                        if (!resp.optBoolean("success", false)) {
                            Toast.makeText(this, resp.optString("message", "Failed"),
                                    Toast.LENGTH_SHORT).show();
                            return;
                        }
                        JSONObject o = resp.getJSONObject("location");
                        currentLocation = StorageLocation.fromJson(o);
                        render(currentLocation);
                    } catch (Exception e) {
                        Toast.makeText(this, "Parse error", Toast.LENGTH_SHORT).show();
                    }
                },
                err -> Toast.makeText(this, "Network error", Toast.LENGTH_SHORT).show());
        ApiClient.getInstance(this).add(req);
    }

    private void render(StorageLocation l) {
        name.setText(l.name);
        address.setText(l.address);
        price.setText(CurrencyUtils.format(l.pricePerDay) + " / day");
        slots.setText("Available slots: " + l.availableSlots + " / " + l.totalSlots);
        description.setText(l.description != null ? l.description : "");
        if (l.imageUri != null && !l.imageUri.isEmpty()) {
            String full = l.imageUri.startsWith("http") ? l.imageUri : (Constants.BASE_URL + l.imageUri);
            Glide.with(this).load(full).centerCrop().into(image);
        }
        boolean canBook = l.availableSlots > 0;
        bookBtn.setEnabled(canBook);
        bookBtn.setText(canBook ? getString(R.string.book_now) : "No slots available");
    }

    private void confirmDelete() {
        new AlertDialog.Builder(this)
                .setTitle("Delete location")
                .setMessage("Are you sure?")
                .setPositiveButton("Delete", (d, w) -> doDelete())
                .setNegativeButton("Cancel", null)
                .show();
    }

    private void doDelete() {
        String url = Constants.EP_LOCATIONS + "?id=" + locationId;
        JsonBodyRequest req = new JsonBodyRequest(Request.Method.DELETE, url, null,
                resp -> {
                    if (resp.optBoolean("success", false)) {
                        Toast.makeText(this, "Deleted", Toast.LENGTH_SHORT).show();
                        finish();
                    } else {
                        Toast.makeText(this, resp.optString("message", "Failed"),
                                Toast.LENGTH_SHORT).show();
                    }
                },
                err -> Toast.makeText(this, "Network error", Toast.LENGTH_SHORT).show());
        ApiClient.getInstance(this).add(req);
    }
}
