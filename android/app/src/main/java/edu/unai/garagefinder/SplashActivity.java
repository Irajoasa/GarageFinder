package edu.unai.garagefinder;

import android.content.Intent;
import android.os.Bundle;

import androidx.appcompat.app.AppCompatActivity;

import edu.unai.garagefinder.admin.AdminHomeActivity;
import edu.unai.garagefinder.auth.LoginActivity;
import edu.unai.garagefinder.customer.CustomerHomeActivity;
import edu.unai.garagefinder.util.SessionManager;

public class SplashActivity extends AppCompatActivity {
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        SessionManager session = new SessionManager(this);
        Intent next;
        if (!session.isLoggedIn()) {
            next = new Intent(this, LoginActivity.class);
        } else if (session.isAdmin()) {
            next = new Intent(this, AdminHomeActivity.class);
        } else {
            next = new Intent(this, CustomerHomeActivity.class);
        }
        startActivity(next);
        finish();
    }
}
