package edu.unai.garagefinder.admin;

import android.Manifest;
import android.app.Activity;
import android.content.ContentValues;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.provider.MediaStore;
import android.text.TextUtils;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.ProgressBar;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.widget.Toolbar;
import androidx.core.content.ContextCompat;

import com.android.volley.AuthFailureError;
import com.android.volley.NetworkResponse;
import com.android.volley.ParseError;
import com.android.volley.Request;
import com.android.volley.Response;
import com.android.volley.toolbox.HttpHeaderParser;
import com.android.volley.toolbox.StringRequest;
import com.bumptech.glide.Glide;

import org.json.JSONObject;

import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.Map;

import edu.unai.garagefinder.R;
import edu.unai.garagefinder.api.ApiClient;
import edu.unai.garagefinder.api.JsonBodyRequest;
import edu.unai.garagefinder.model.StorageLocation;
import edu.unai.garagefinder.util.Constants;

public class LocationFormActivity extends AppCompatActivity {
    public static final String EXTRA_LOCATION_ID = "location_id";

    private int locationId = 0;
    private boolean isEdit = false;
    private String uploadedImagePath = "";

    private EditText nameInput, addressInput, totalSlotsInput, priceInput, descriptionInput;
    private ImageView imagePreview;
    private Button btnCamera, btnGallery, btnSave;
    private ProgressBar progress;

    private Uri cameraImageUri;

    private final ActivityResultLauncher<Uri> cameraLauncher =
            registerForActivityResult(new ActivityResultContracts.TakePicture(), success -> {
                if (success && cameraImageUri != null) {
                    Glide.with(this).load(cameraImageUri).into(imagePreview);
                    uploadImage(cameraImageUri);
                }
            });

    private final ActivityResultLauncher<String> galleryLauncher =
            registerForActivityResult(new ActivityResultContracts.GetContent(), uri -> {
                if (uri != null) {
                    Glide.with(this).load(uri).into(imagePreview);
                    uploadImage(uri);
                }
            });

    private final ActivityResultLauncher<String> cameraPermissionLauncher =
            registerForActivityResult(new ActivityResultContracts.RequestPermission(), granted -> {
                if (granted) launchCamera();
                else Toast.makeText(this, "Camera permission denied", Toast.LENGTH_SHORT).show();
            });

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_location_form);

        Toolbar toolbar = findViewById(R.id.toolbar);
        setSupportActionBar(toolbar);
        getSupportActionBar().setDisplayHomeAsUpEnabled(true);
        toolbar.setNavigationOnClickListener(v -> finish());

        nameInput = findViewById(R.id.input_name);
        addressInput = findViewById(R.id.input_address);
        totalSlotsInput = findViewById(R.id.input_slots);
        priceInput = findViewById(R.id.input_price);
        descriptionInput = findViewById(R.id.input_description);
        imagePreview = findViewById(R.id.image_preview);
        btnCamera = findViewById(R.id.btn_camera);
        btnGallery = findViewById(R.id.btn_gallery);
        btnSave = findViewById(R.id.btn_save);
        progress = findViewById(R.id.progress);

        btnCamera.setOnClickListener(v -> requestCamera());
        btnGallery.setOnClickListener(v -> galleryLauncher.launch("image/*"));
        btnSave.setOnClickListener(v -> submit());

        locationId = getIntent().getIntExtra(EXTRA_LOCATION_ID, 0);
        isEdit = locationId > 0;
        toolbar.setTitle(isEdit ? "Edit location" : getString(R.string.add_location));
        if (isEdit) loadExisting();
    }

    private void requestCamera() {
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.CAMERA)
                != PackageManager.PERMISSION_GRANTED) {
            cameraPermissionLauncher.launch(Manifest.permission.CAMERA);
        } else {
            launchCamera();
        }
    }

    private void launchCamera() {
        ContentValues values = new ContentValues();
        values.put(MediaStore.Images.Media.DISPLAY_NAME, "gf_" + System.currentTimeMillis() + ".jpg");
        values.put(MediaStore.Images.Media.MIME_TYPE, "image/jpeg");
        cameraImageUri = getContentResolver().insert(
                MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values);
        if (cameraImageUri != null) {
            cameraLauncher.launch(cameraImageUri);
        } else {
            Toast.makeText(this, "Could not create camera file", Toast.LENGTH_SHORT).show();
        }
    }

    private void loadExisting() {
        String url = Constants.EP_LOCATIONS + "?id=" + locationId;
        StringRequest req = new StringRequest(Request.Method.GET, url,
                body -> {
                    try {
                        JSONObject resp = new JSONObject(body);
                        if (!resp.optBoolean("success", false)) return;
                        StorageLocation l = StorageLocation.fromJson(resp.getJSONObject("location"));
                        nameInput.setText(l.name);
                        addressInput.setText(l.address);
                        totalSlotsInput.setText(String.valueOf(l.totalSlots));
                        priceInput.setText(String.valueOf(l.pricePerDay));
                        descriptionInput.setText(l.description);
                        uploadedImagePath = l.imageUri != null ? l.imageUri : "";
                        if (!uploadedImagePath.isEmpty()) {
                            String full = uploadedImagePath.startsWith("http")
                                    ? uploadedImagePath : (Constants.BASE_URL + uploadedImagePath);
                            Glide.with(this).load(full).into(imagePreview);
                        }
                    } catch (Exception ignored) {}
                }, err -> {});
        ApiClient.getInstance(this).add(req);
    }

    private void uploadImage(Uri uri) {
        progress.setVisibility(View.VISIBLE);
        try {
            InputStream is = getContentResolver().openInputStream(uri);
            if (is == null) throw new Exception("Cannot open image");
            ByteArrayOutputStream bos = new ByteArrayOutputStream();
            byte[] buf = new byte[8192];
            int n;
            while ((n = is.read(buf)) > 0) bos.write(buf, 0, n);
            is.close();
            byte[] bytes = bos.toByteArray();

            MultipartRequest req = new MultipartRequest(Constants.EP_UPLOAD_IMAGE,
                    "image", "upload.jpg", "image/jpeg", bytes,
                    resp -> {
                        progress.setVisibility(View.GONE);
                        if (resp.optBoolean("success", false)) {
                            uploadedImagePath = resp.optString("image_uri", "");
                            Toast.makeText(this, "Image uploaded", Toast.LENGTH_SHORT).show();
                        } else {
                            Toast.makeText(this, resp.optString("message", "Upload failed"),
                                    Toast.LENGTH_SHORT).show();
                        }
                    },
                    err -> {
                        progress.setVisibility(View.GONE);
                        Toast.makeText(this, "Upload failed", Toast.LENGTH_SHORT).show();
                    });
            ApiClient.getInstance(this).add(req);
        } catch (Exception e) {
            progress.setVisibility(View.GONE);
            Toast.makeText(this, "Failed to read image", Toast.LENGTH_SHORT).show();
        }
    }

    private void submit() {
        String name = nameInput.getText().toString().trim();
        String address = addressInput.getText().toString().trim();
        String slotsStr = totalSlotsInput.getText().toString().trim();
        String priceStr = priceInput.getText().toString().trim();
        String desc = descriptionInput.getText().toString().trim();

        if (TextUtils.isEmpty(name) || TextUtils.isEmpty(address)
                || TextUtils.isEmpty(slotsStr) || TextUtils.isEmpty(priceStr)) {
            Toast.makeText(this, "Fill all required fields", Toast.LENGTH_SHORT).show();
            return;
        }
        int slots;
        double price;
        try {
            slots = Integer.parseInt(slotsStr);
            price = Double.parseDouble(priceStr);
        } catch (NumberFormatException e) {
            Toast.makeText(this, "Invalid number", Toast.LENGTH_SHORT).show();
            return;
        }

        progress.setVisibility(View.VISIBLE);
        btnSave.setEnabled(false);

        JSONObject body = new JSONObject();
        try {
            if (isEdit) body.put("id", locationId);
            body.put("name", name);
            body.put("address", address);
            body.put("total_slots", slots);
            body.put("price_per_day", price);
            body.put("description", desc);
            body.put("image_uri", uploadedImagePath);
        } catch (Exception e) {
            progress.setVisibility(View.GONE);
            btnSave.setEnabled(true);
            return;
        }

        int method = isEdit ? Request.Method.PUT : Request.Method.POST;
        JsonBodyRequest req = new JsonBodyRequest(method, Constants.EP_LOCATIONS, body,
                resp -> {
                    progress.setVisibility(View.GONE);
                    btnSave.setEnabled(true);
                    if (resp.optBoolean("success", false)) {
                        Toast.makeText(this, isEdit ? "Updated" : "Created",
                                Toast.LENGTH_SHORT).show();
                        finish();
                    } else {
                        Toast.makeText(this, resp.optString("message", "Failed"),
                                Toast.LENGTH_SHORT).show();
                    }
                },
                err -> {
                    progress.setVisibility(View.GONE);
                    btnSave.setEnabled(true);
                    Toast.makeText(this, "Network error", Toast.LENGTH_SHORT).show();
                });
        ApiClient.getInstance(this).add(req);
    }

    /** Minimal multipart Volley request for image upload. */
    static class MultipartRequest extends Request<JSONObject> {
        private static final String LINE_FEED = "\r\n";
        private final String boundary = "----GFBoundary" + System.currentTimeMillis();
        private final String fieldName;
        private final String fileName;
        private final String mimeType;
        private final byte[] fileData;
        private final Response.Listener<JSONObject> listener;

        MultipartRequest(String url, String fieldName, String fileName, String mimeType,
                         byte[] fileData, Response.Listener<JSONObject> listener,
                         Response.ErrorListener errorListener) {
            super(Method.POST, url, errorListener);
            this.fieldName = fieldName;
            this.fileName = fileName;
            this.mimeType = mimeType;
            this.fileData = fileData;
            this.listener = listener;
        }

        @Override public String getBodyContentType() {
            return "multipart/form-data; boundary=" + boundary;
        }

        @Override public byte[] getBody() throws AuthFailureError {
            ByteArrayOutputStream bos = new ByteArrayOutputStream();
            try {
                bos.write(("--" + boundary + LINE_FEED).getBytes(StandardCharsets.UTF_8));
                bos.write(("Content-Disposition: form-data; name=\"" + fieldName
                        + "\"; filename=\"" + fileName + "\"" + LINE_FEED)
                        .getBytes(StandardCharsets.UTF_8));
                bos.write(("Content-Type: " + mimeType + LINE_FEED + LINE_FEED)
                        .getBytes(StandardCharsets.UTF_8));
                bos.write(fileData);
                bos.write(LINE_FEED.getBytes(StandardCharsets.UTF_8));
                bos.write(("--" + boundary + "--" + LINE_FEED).getBytes(StandardCharsets.UTF_8));
            } catch (Exception e) {
                return new byte[0];
            }
            return bos.toByteArray();
        }

        @Override protected Response<JSONObject> parseNetworkResponse(NetworkResponse response) {
            try {
                String json = new String(response.data,
                        HttpHeaderParser.parseCharset(response.headers, "utf-8"));
                return Response.success(new JSONObject(json),
                        HttpHeaderParser.parseCacheHeaders(response));
            } catch (Exception e) {
                return Response.error(new ParseError(e));
            }
        }

        @Override protected void deliverResponse(JSONObject response) {
            listener.onResponse(response);
        }

        @Override public Map<String, String> getHeaders() {
            Map<String, String> h = new HashMap<>();
            h.put("Accept", "application/json");
            return h;
        }
    }
}
