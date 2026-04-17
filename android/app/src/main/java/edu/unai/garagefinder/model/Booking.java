package edu.unai.garagefinder.model;

import org.json.JSONException;
import org.json.JSONObject;

public class Booking {
    public int id;
    public int userId;
    public int locationId;
    public long startDate;
    public long endDate;
    public String vehiclePlate;
    public String vehicleType;
    public double totalPrice;
    public String status;
    public String userName;
    public String userEmail;
    public String locationName;
    public String locationAddress;

    public static Booking fromJson(JSONObject o) throws JSONException {
        Booking b = new Booking();
        b.id = o.optInt("id");
        b.userId = o.optInt("user_id");
        b.locationId = o.optInt("location_id");
        b.startDate = o.optLong("start_date");
        b.endDate = o.optLong("end_date");
        b.vehiclePlate = o.optString("vehicle_plate", "");
        b.vehicleType = o.optString("vehicle_type", "");
        b.totalPrice = o.optDouble("total_price", 0);
        b.status = o.optString("status", "pending");
        b.userName = o.optString("user_name", "");
        b.userEmail = o.optString("user_email", "");
        b.locationName = o.optString("location_name", "");
        b.locationAddress = o.optString("location_address", "");
        return b;
    }
}
