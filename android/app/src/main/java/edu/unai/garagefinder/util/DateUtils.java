package edu.unai.garagefinder.util;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;
import java.util.TimeZone;
import java.util.concurrent.TimeUnit;

public final class DateUtils {
    private DateUtils() {}

    private static final SimpleDateFormat DATE_FMT =
            new SimpleDateFormat("dd MMM yyyy", Locale.getDefault());

    public static String formatDate(long epochMillis) {
        if (epochMillis <= 0) return "-";
        return DATE_FMT.format(new Date(epochMillis));
    }

    public static long startOfDay(long epochMillis) {
        java.util.Calendar c = java.util.Calendar.getInstance();
        c.setTimeInMillis(epochMillis);
        c.set(java.util.Calendar.HOUR_OF_DAY, 0);
        c.set(java.util.Calendar.MINUTE, 0);
        c.set(java.util.Calendar.SECOND, 0);
        c.set(java.util.Calendar.MILLISECOND, 0);
        return c.getTimeInMillis();
    }

    /** Inclusive day count: a booking from day X to day X still costs 1 day. */
    public static int daysBetween(long startMillis, long endMillis) {
        if (endMillis < startMillis) return 0;
        long diff = endMillis - startMillis;
        long days = TimeUnit.MILLISECONDS.toDays(diff);
        if (days < 1) days = 1;
        return (int) days;
    }
}
