package edu.unai.garagefinder.util;

import java.text.NumberFormat;
import java.util.Locale;

public final class CurrencyUtils {
    private CurrencyUtils() {}

    private static final NumberFormat FMT =
            NumberFormat.getNumberInstance(new Locale("id", "ID"));

    public static String format(double v) {
        return "Rp " + FMT.format(v);
    }
}
