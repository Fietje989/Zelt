package de.zeltmod;

import java.util.Locale;
import java.util.regex.Pattern;

final class Money {
    static final String NUMBER = "\\d[\\d.,]*\\s?[KkMmBb]?(?![A-Za-z])";
    private static final Pattern THOUSANDS = Pattern.compile("\\d{1,3}([.,]\\d{3})+");

    /** Versteht 500000, 500.000, 500,000, 1,5M, 78.35M. Gibt -1 bei Unsinn zurück. */
    static double parse(String text) {
        String s = text.replace("$", "").replace(" ", "").toUpperCase(Locale.ROOT);
        if (s.isEmpty()) return -1;
        double factor = switch (s.charAt(s.length() - 1)) {
            case 'K' -> 1e3; case 'M' -> 1e6; case 'B' -> 1e9; default -> 1;
        };
        if (factor > 1) s = s.substring(0, s.length() - 1);
        if (factor == 1 && THOUSANDS.matcher(s).matches()) s = s.replaceAll("[.,]", "");
        else if (s.contains(",") && s.contains(".")) s = s.replace(",", "");
        else s = s.replace(',', '.');
        try { return Double.parseDouble(s) * factor; } catch (NumberFormatException e) { return -1; }
    }

    static String format(double v) {
        if (v >= 1e9) return String.format(Locale.US, "%.2fB", v / 1e9);
        if (v >= 1e6) return String.format(Locale.US, "%.2fM", v / 1e6);
        if (v >= 1e3) return String.format(Locale.US, "%.1fK", v / 1e3);
        return String.format(Locale.US, "%.0f", v);
    }

    /** Exakter Betrag für /pay. */
    static String exact(double v) { return String.valueOf(Math.round(v)); }
}
