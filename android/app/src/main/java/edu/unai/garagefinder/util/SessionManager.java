package edu.unai.garagefinder.util;

import android.content.Context;
import android.content.SharedPreferences;

import edu.unai.garagefinder.model.User;

/** Stores the logged-in user in SharedPreferences. */
public class SessionManager {
    private static final String PREFS_NAME = "garagefinder_session";
    private static final String KEY_USER_ID   = "user_id";
    private static final String KEY_EMAIL     = "email";
    private static final String KEY_FULL_NAME = "full_name";
    private static final String KEY_PHONE     = "phone";
    private static final String KEY_ROLE      = "role";

    private final SharedPreferences prefs;

    public SessionManager(Context ctx) {
        this.prefs = ctx.getApplicationContext()
                .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
    }

    public void save(User user) {
        prefs.edit()
                .putInt(KEY_USER_ID, user.id)
                .putString(KEY_EMAIL, user.email)
                .putString(KEY_FULL_NAME, user.fullName)
                .putString(KEY_PHONE, user.phone)
                .putString(KEY_ROLE, user.role)
                .apply();
    }

    public User getUser() {
        int id = prefs.getInt(KEY_USER_ID, 0);
        if (id <= 0) return null;
        User u = new User();
        u.id = id;
        u.email = prefs.getString(KEY_EMAIL, "");
        u.fullName = prefs.getString(KEY_FULL_NAME, "");
        u.phone = prefs.getString(KEY_PHONE, "");
        u.role = prefs.getString(KEY_ROLE, Constants.ROLE_CUSTOMER);
        return u;
    }

    public boolean isLoggedIn() {
        return prefs.getInt(KEY_USER_ID, 0) > 0;
    }

    public boolean isAdmin() {
        return Constants.ROLE_ADMIN.equalsIgnoreCase(prefs.getString(KEY_ROLE, ""));
    }

    public void clear() {
        prefs.edit().clear().apply();
    }
}
