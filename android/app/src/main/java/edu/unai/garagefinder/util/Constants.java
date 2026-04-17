package edu.unai.garagefinder.util;

public final class Constants {
    private Constants() {}

    // Base URL for the PHP backend hosted on XAMPP.
    // 10.0.2.2 is the special alias that the Android emulator uses to reach the host machine's localhost.
    // For a physical device, change this to your computer's LAN IP (e.g. http://192.168.1.10/garagefinder/).
    public static final String BASE_URL = "http://10.0.2.2/garagefinder/";

    public static final String API_BASE = BASE_URL + "backend/api/";

    public static final String EP_REGISTER     = API_BASE + "register.php";
    public static final String EP_LOGIN        = API_BASE + "login.php";
    public static final String EP_LOCATIONS    = API_BASE + "locations.php";
    public static final String EP_BOOKINGS     = API_BASE + "bookings.php";
    public static final String EP_UPLOAD_IMAGE = API_BASE + "upload_image.php";

    public static final String ROLE_ADMIN    = "admin";
    public static final String ROLE_CUSTOMER = "customer";

    public static final String STATUS_PENDING    = "pending";
    public static final String STATUS_CONFIRMED  = "confirmed";
    public static final String STATUS_COMPLETED  = "completed";
    public static final String STATUS_CANCELLED  = "cancelled";
}
