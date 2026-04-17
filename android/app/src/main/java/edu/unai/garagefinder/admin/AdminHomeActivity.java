package edu.unai.garagefinder.admin;

import android.content.Intent;
import android.os.Bundle;
import android.view.Menu;
import android.view.MenuItem;

import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.widget.Toolbar;
import androidx.fragment.app.Fragment;

import com.google.android.material.bottomnavigation.BottomNavigationView;

import edu.unai.garagefinder.R;
import edu.unai.garagefinder.auth.LoginActivity;
import edu.unai.garagefinder.customer.LocationListFragment;
import edu.unai.garagefinder.util.SessionManager;

public class AdminHomeActivity extends AppCompatActivity {

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_home);

        Toolbar toolbar = findViewById(R.id.toolbar);
        toolbar.setTitle(getString(R.string.app_name) + " (Admin)");
        setSupportActionBar(toolbar);

        BottomNavigationView bottom = findViewById(R.id.bottom_nav);
        bottom.getMenu().clear();
        bottom.inflateMenu(R.menu.menu_admin);
        bottom.setOnItemSelectedListener(item -> {
            int id = item.getItemId();
            if (id == R.id.nav_locations) {
                showFragment(LocationListFragment.newInstance(true));
                return true;
            } else if (id == R.id.nav_all_bookings) {
                showFragment(AdminBookingsFragment.newInstance());
                return true;
            }
            return false;
        });

        if (savedInstanceState == null) {
            showFragment(LocationListFragment.newInstance(true));
        }
    }

    private void showFragment(Fragment f) {
        getSupportFragmentManager().beginTransaction()
                .replace(R.id.fragment_container, f)
                .commit();
    }

    @Override
    public boolean onCreateOptionsMenu(Menu menu) {
        getMenuInflater().inflate(R.menu.menu_top, menu);
        return true;
    }

    @Override
    public boolean onOptionsItemSelected(MenuItem item) {
        if (item.getItemId() == R.id.action_logout) {
            new SessionManager(this).clear();
            Intent i = new Intent(this, LoginActivity.class);
            i.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_NEW_TASK);
            startActivity(i);
            finish();
            return true;
        }
        return super.onOptionsItemSelected(item);
    }
}
