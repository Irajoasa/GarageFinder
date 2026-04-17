package edu.unai.garagefinder.model;

import org.json.JSONException;
import org.json.JSONObject;

public class StorageLocation {
    public int id;
    public String name;
    public String address;
    public int totalSlots;
    public int availableSlots;
    public double pricePerDay;
    public String description;
    public String imageUri;

    public static StorageLocation fromJson(JSONObject o) throws JSONException {
        StorageLocation l = new StorageLocation();
        l.id = o.optInt("id", 0);
        l.name = o.optString("name", "");
        l.address = o.optString("address", "");
        l.totalSlots = o.optInt("total_slots", 0);
        l.availableSlots = o.optInt("available_slots", 0);
        l.pricePerDay = o.optDouble("price_per_day", 0);
        l.description = o.optString("description", "");
        l.imageUri = o.optString("image_uri", "");
        return l;
    }
}
