package edu.unai.garagefinder.auth;

import android.os.Bundle;
import android.text.TextUtils;
import android.util.Patterns;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.android.volley.Request;

import org.json.JSONObject;

import edu.unai.garagefinder.R;
import edu.unai.garagefinder.api.ApiClient;
import edu.unai.garagefinder.api.JsonBodyRequest;
import edu.unai.garagefinder.util.Constants;

public class RegisterActivity extends AppCompatActivity {
    private EditText emailInput, passwordInput, nameInput, phoneInput;
    private Button registerButton;
    private TextView loginLink;
    private ProgressBar progress;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_register);

        emailInput = findViewById(R.id.input_email);
        passwordInput = findViewById(R.id.input_password);
        nameInput = findViewById(R.id.input_name);
        phoneInput = findViewById(R.id.input_phone);
        registerButton = findViewById(R.id.btn_register);
        loginLink = findViewById(R.id.link_login);
        progress = findViewById(R.id.progress);

        registerButton.setOnClickListener(v -> doRegister());
        loginLink.setOnClickListener(v -> finish());
    }

    private void doRegister() {
        String email = emailInput.getText().toString().trim();
        String password = passwordInput.getText().toString();
        String name = nameInput.getText().toString().trim();
        String phone = phoneInput.getText().toString().trim();

        if (TextUtils.isEmpty(name)) { toast("Full name required"); return; }
        if (!Patterns.EMAIL_ADDRESS.matcher(email).matches()) { toast("Invalid email"); return; }
        if (password.length() < 6) { toast("Password min 6 chars"); return; }
        if (TextUtils.isEmpty(phone) || phone.length() < 6) { toast("Invalid phone"); return; }

        setLoading(true);
        JSONObject body = new JSONObject();
        try {
            body.put("email", email);
            body.put("password", password);
            body.put("full_name", name);
            body.put("phone", phone);
        } catch (Exception e) {
            setLoading(false);
            return;
        }

        JsonBodyRequest req = new JsonBodyRequest(Request.Method.POST,
                Constants.EP_REGISTER, body,
                resp -> {
                    setLoading(false);
                    if (resp.optBoolean("success", false)) {
                        toast("Registration successful. Please login.");
                        finish();
                    } else {
                        toast(resp.optString("message", "Registration failed"));
                    }
                },
                err -> {
                    setLoading(false);
                    String msg = "Network error";
                    if (err != null && err.networkResponse != null && err.networkResponse.data != null) {
                        try {
                            JSONObject o = new JSONObject(new String(err.networkResponse.data));
                            msg = o.optString("message", msg);
                        } catch (Exception ignored) {
                            msg = "HTTP " + err.networkResponse.statusCode;
                        }
                    }
                    toast(msg);
                });
        ApiClient.getInstance(this).add(req);
    }

    private void setLoading(boolean loading) {
        progress.setVisibility(loading ? View.VISIBLE : View.GONE);
        registerButton.setEnabled(!loading);
    }

    private void toast(String m) {
        Toast.makeText(this, m, Toast.LENGTH_SHORT).show();
    }
}
