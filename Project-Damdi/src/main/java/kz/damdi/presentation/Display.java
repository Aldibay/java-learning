package kz.damdi.presentation;

import kz.damdi.domain.Hours;

import java.time.LocalTime;
import java.util.Locale;

public final class Display {
    private Display() {}

    public static String price(int tenge) {
        return String.format(Locale.US, "%,d ₸", tenge).replace(',', ' ');
    }

    public static String rating(double value) {
        return String.format(Locale.ROOT, "%.1f", value);
    }

    public static String count(int n) {
        int digit = n % 10;
        String unit =
                n % 100 >= 11 && n % 100 <= 14
                        ? "мест"
                        : digit == 1 ? "место" : digit >= 2 && digit <= 4 ? "места" : "мест";
        return n + " " + unit;
    }

    public static String status(Hours h, LocalTime now) {
        if (h.alwaysOpen()) return "Круглосуточно";
        return h.isOpen(now) ? "Открыто до " + h.until() : "Откроется в " + h.from();
    }
}
