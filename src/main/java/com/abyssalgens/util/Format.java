package com.abyssalgens.util;

import java.text.DecimalFormat;
import java.util.Locale;

/** Number formatting (1.5K, 2.3M ...) and parsing of amounts like "1.5k", "2m" or "1e6". */
public final class Format {

    private static final String[] SUFFIXES =
            {"", "K", "M", "B", "T", "Qa", "Qi", "Sx", "Sp", "Oc", "No", "Dc",
             "Ud", "Dd", "Td", "Qad", "Qid", "Sxd", "Spd", "Ocd", "Nod", "Vg",
             "Uvg", "Dvg", "Tvg", "Qavg", "Qivg", "Sxvg", "Spvg", "Ocvg", "Novg", "Tg"};

    private static final ThreadLocal<DecimalFormat> SHORT =
            ThreadLocal.withInitial(() -> new DecimalFormat("0.##"));
    private static final ThreadLocal<DecimalFormat> FULL =
            ThreadLocal.withInitial(() -> new DecimalFormat("#,##0.##"));

    private Format() {}

    /** 1234567 -> "1.23M" */
    public static String compact(double value) {
        if (Double.isNaN(value) || Double.isInfinite(value)) return "∞";
        String sign = value < 0 ? "-" : "";
        double abs = Math.abs(value);
        if (abs < 1000) return sign + SHORT.get().format(abs);

        // economy overhaul: past the last suffix (1e93+) show scientific notation instead of "1000000Tg"
        if (abs >= 1e96) return sign + String.format(Locale.ROOT, "%.2fe%d", abs / Math.pow(10, Math.floor(Math.log10(abs))), (int) Math.floor(Math.log10(abs)));
        int index = Math.min((int) (Math.log10(abs) / 3), SUFFIXES.length - 1);
        double scaled = abs / Math.pow(1000, index);
        // 999.999K rounds to "1000K" -> bump to "1M"
        if (scaled >= 999.995 && index < SUFFIXES.length - 1) {
            index++;
            scaled /= 1000;
        }
        return sign + SHORT.get().format(scaled) + SUFFIXES[index];
    }

    /** 1234567 -> "1,234,567" */
    public static String full(double value) {
        return FULL.get().format(value);
    }

    /** Parses "100", "1.5k", "2M", "3qa", "1e6". Returns null if invalid or not positive. */
    public static Double parse(String input) {
        if (input == null || input.isBlank()) return null;
        String text = input.trim().toLowerCase(Locale.ROOT).replace(",", "");
        double multiplier = 1;
        for (int i = SUFFIXES.length - 1; i >= 1; i--) {
            String suffix = SUFFIXES[i].toLowerCase(Locale.ROOT);
            if (text.endsWith(suffix)) {
                multiplier = Math.pow(1000, i);
                text = text.substring(0, text.length() - suffix.length());
                break;
            }
        }
        try {
            double value = Double.parseDouble(text) * multiplier;
            if (Double.isNaN(value) || Double.isInfinite(value) || value <= 0) return null;
            return value;
        } catch (NumberFormatException e) {
            return null;
        }
    }
}
