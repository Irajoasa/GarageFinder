package edu.unai.garagefinder.model;

import org.json.JSONException;
import org.json.JSONObject;

public class User {
    public int id;
    public String email;
    public String fullName;
    public String phone;
    public String role;

    public static User fromJson(JSONObject o) throws JSONException {
        User u = new User();
        u.id = o.optInt("id", 0);
        u.email = o.optString("email", "");
        u.fullName = o.optString("full_name", "");
        u.phone = o.optString("phone", "");
        u.role = o.optString("role", "customer");
        return u;
    }
}
