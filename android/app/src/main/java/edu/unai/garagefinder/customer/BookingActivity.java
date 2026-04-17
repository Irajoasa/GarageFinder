package edu.unai.garagefinder.customer;

import android.app.DatePickerDialog;
import android.os.Bundle;
import android.text.TextUtils;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.widget.Toolbar;

import com.android.volley.Request;

import org.json.JSONObject;

import java.util.Calendar;

import edu.unai.garagefinder.R;
import edu.unai.garagefinder.api.ApiClient;
import edu.unai.garagefinder.api.JsonBodyRequest;
import edu.unai.garagefinder.model.User;
import edu.unai.garagefinder.util.Constants;
import edu.unai.garagefinder.util.CurrencyUtils;
import edu.unai.garagefinder.util.DateUtils;
import edu.unai.garagefinder.util.SessionManager;

public class BookingActivity extends AppCompatActivity {
    public static final String EXTRA_LOCATION_ID    = "location_id";
    public static final String EXTRA_LOCATION_NAME  = "location_name";
    public static final String EXTRA_PRICE_PER_DAY  = "price_per_day";

    private int locationId;
    private double pricePerDay;

    private long startMillis = 0, endMillis = 0;
    private TextView startLabel, endLabel, totalLabel, infoLabel;
    private EditText plateInput, typeInput;
    private Button btnStart, btnEnd, btnSubmit;
    private ProgressBar progress;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_booking);

        Toolbar toolbar = findViewById(R.id.toolbar);
        setSupportActionBar(toolbar);
        getSupportActionBar().setDisplayHomeAsUpEnabled(true);
        toolbar.setNavigationOnClickListener(v -> finish());

        locationId = getIntent().getIntExtra(EXTRA_LOCATION_ID, 0);
        String locName = getIntent().getStringExtra(EXTRA_LOCATION_NAME);
        pricePerDay = getIntent().getDoubleExtra(EXTRA_PRICE_PER_DAY, 0);

        infoLabel = findViewById(R.id.info);
        startLabel = findViewById(R.id.start_label);
        endLabel = findViewById(R.id.end_label);
        totalLabel = findViewById(R.id.total_label);
        plateInput = findViewById(R.id.input_plate);
        typeInput = findViewById(R.id.input_type);
        btnStart = findViewById(R.id.btn_start_date);
        btnEnd = findViewById(R.id.btn_end_date);
        btnSubmit = findViewById(R.id.btn_submit);
        progress = findViewById(R.id.progress);

        infoLabel.setText(locName + " • " + CurrencyUtils.format(pricePerDay) + " / day");

        btnStart.setOnClickListener(v -> pickDate(true));
        btnEnd.setOnClickListener(v -> pickDate(false));
        btnSubmit.setOnClickListener(v -> submit());
        updateTotal();
    }

    private void pickDate(boolean isStart) {
        Calendar c = Calendar.getInstance();
        long base = isStart ? (startMillis > 0 ? startMillis : System.currentTimeMillis())
                             : (endMillis > 0 ? endMillis : (startMillis > 0 ? startMillis : System.currentTimeMillis()));
        c.setTimeInMillis(base);
        DatePickerDialog dlg = new DatePickerDialog(this,
                (view, y, m, d) -> {
                    Calendar picked = Calendar.getInstance();
                    picked.set(y, m, d, 0, 0, 0);
                    picked.set(Calendar.MILLISECOND, 0);
                    long v = picked.getTimeInMillis();
                    if (isStart) {
                        startMillis = v;
                        startLabel.setText(DateUtils.formatDate(v));
                        if (endMillis > 0 && endMillis < startMillis) {
                            endMillis = startMillis;
                            endLabel.setText(DateUtils.formatDate(endMillis));
                        }
                    } else {
                        if (startMillis > 0 && v < startMillis) {
                            Toast.makeText(this, "End date must be ≥ start date", Toast.LENGTH_SHORT).show();
                            return;
                        }
                        endMillis = v;
                        endLabel.setText(DateUtils.formatDate(v));
                    }
                    updateTotal();
                },
                c.get(Calendar.YEAR), c.get(Calendar.MONTH), c.get(Calendar.DAY_OF_MONTH));
        dlg.getDatePicker().setMinDate(DateUtils.startOfDay(System.currentTimeMillis()));
        dlg.show();
    }

    private void updateTotal() {
        int days = 0;
        if (startMillis > 0 && endMillis > 0) {
            days = DateUtils.daysBetween(startMillis, endMillis);
            if (days < 1) days = 1;
        }
        double total = days * pricePerDay;
        totalLabel.setText("Duration: " + days + " day(s)  •  Total: " + CurrencyUtils.format(total));
    }

    private void submit() {
        if (startMillis <= 0 || endMillis <= 0) { toast("Pick start & end dates"); return; }
        if (endMillis < startMillis) { toast("End date must be ≥ start date"); return; }
        String plate = plateInput.getText().toString().trim();
        String type = typeInput.getText().toString().trim();
        if (TextUtils.isEmpty(plate) || TextUtils.isEmpty(type)) { toast("Plate & type required"); return; }

        User user = new SessionManager(this).getUser();
        if (user == null) { toast("Not logged in"); return; }

        setLoading(true);
        JSONObject body = new JSONObject();
        try {
            body.put("user_id", user.id);
            body.put("location_id", locationId);
            body.put("start_date", startMillis);
            body.put("end_date", endMillis);
            body.put("vehicle_plate", plate);
            body.put("vehicle_type", type);
        } catch (Exception e) {
            setLoading(false);
            return;
        }

        JsonBodyRequest req = new JsonBodyRequest(Request.Method.POST,
                Constants.EP_BOOKINGS, body,
                resp -> {
                    setLoading(false);
                    if (resp.optBoolean("success", false)) {
                        toast("Booking created");
                        finish();
                    } else {
                        toast(resp.optString("message", "Failed"));
                    }
                },
                err -> {
                    setLoading(false);
                    String msg = "Network error";
                    if (err != null && err.networkResponse != null && err.networkResponse.data != null) {
                        try {
                            JSONObject o = new JSONObject(new String(err.networkResponse.data));
                            msg = o.optString("message", msg);
                        } catch (Exception ignored) {}
                    }
                    toast(msg);
                });
        ApiClient.getInstance(this).add(req);
    }

    private void setLoading(boolean l) {
        progress.setVisibility(l ? View.VISIBLE : View.GONE);
        btnSubmit.setEnabled(!l);
    }

    private void toast(String m) {
        Toast.makeText(this, m, Toast.LENGTH_SHORT).show();
    }
}
