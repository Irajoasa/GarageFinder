package edu.unai.garagefinder.auth;

import android.content.Intent;
import android.os.Bundle;
import android.text.TextUtils;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.android.volley.Request;
import com.android.volley.toolbox.StringRequest;

import org.json.JSONObject;

import edu.unai.garagefinder.R;
import edu.unai.garagefinder.admin.AdminHomeActivity;
import edu.unai.garagefinder.api.ApiClient;
import edu.unai.garagefinder.api.JsonBodyRequest;
import edu.unai.garagefinder.customer.CustomerHomeActivity;
import edu.unai.garagefinder.model.User;
import edu.unai.garagefinder.util.Constants;
import edu.unai.garagefinder.util.SessionManager;

public class LoginActivity extends AppCompatActivity {
    private EditText emailInput, passwordInput;
    private Button loginButton;
    private TextView registerLink;
    private ProgressBar progress;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_login);

        emailInput = findViewById(R.id.input_email);
        passwordInput = findViewById(R.id.input_password);
        loginButton = findViewById(R.id.btn_login);
        registerLink = findViewById(R.id.link_register);
        progress = findViewById(R.id.progress);

        loginButton.setOnClickListener(v -> doLogin());
        registerLink.setOnClickListener(v ->
                startActivity(new Intent(this, RegisterActivity.class)));
    }

    private void doLogin() {
        String email = emailInput.getText().toString().trim();
        String password = passwordInput.getText().toString();
        if (TextUtils.isEmpty(email) || TextUtils.isEmpty(password)) {
            Toast.makeText(this, "Email & password required", Toast.LENGTH_SHORT).show();
            return;
        }

        setLoading(true);
        JSONObject body = new JSONObject();
        try {
            body.put("email", email);
            body.put("password", password);
        } catch (Exception e) {
            setLoading(false);
            return;
        }

        JsonBodyRequest req = new JsonBodyRequest(Request.Method.POST,
                Constants.EP_LOGIN, body,
                resp -> {
                    setLoading(false);
                    boolean ok = resp.optBoolean("success", false);
                    if (!ok) {
                        Toast.makeText(this, resp.optString("message", "Login failed"),
                                Toast.LENGTH_LONG).show();
                        return;
                    }
                    try {
                        JSONObject userJson = resp.getJSONObject("user");
                        User user = User.fromJson(userJson);
                        new SessionManager(this).save(user);
                        Intent next = Constants.ROLE_ADMIN.equalsIgnoreCase(user.role)
                                ? new Intent(this, AdminHomeActivity.class)
                                : new Intent(this, CustomerHomeActivity.class);
                        next.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_NEW_TASK);
                        startActivity(next);
                        finish();
                    } catch (Exception e) {
                        Toast.makeText(this, "Invalid response", Toast.LENGTH_SHORT).show();
                    }
                },
                err -> {
                    setLoading(false);
                    String msg = (err != null && err.networkResponse != null)
                            ? ("HTTP " + err.networkResponse.statusCode)
                            : "Network error";
                    Toast.makeText(this, msg, Toast.LENGTH_LONG).show();
                });
        ApiClient.getInstance(this).add(req);
    }

    private void setLoading(boolean loading) {
        progress.setVisibility(loading ? View.VISIBLE : View.GONE);
        loginButton.setEnabled(!loading);
    }
}
