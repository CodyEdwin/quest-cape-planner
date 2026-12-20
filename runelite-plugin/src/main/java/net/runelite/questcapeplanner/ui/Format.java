package net.runelite.questcapeplanner.ui;

import java.text.NumberFormat;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

/** Pure Java formatting helpers (numbers, XP, percentages, relative sync times). */
public final class Format {
    public static final long MINUTE_MS = 60_000L;
    public static final long HOUR_MS = 60L * MINUTE_MS;
    public static final long DAY_MS = 24L * HOUR_MS;

    private Format() {
    }

    /** Exact comma-separated integer, e.g. {@code 92,787}. */
    public static String number(long value) {
        return NumberFormat.getIntegerInstance(Locale.US).format(value);
    }

    /** Compact XP label, e.g. {@code 3.47M}, {@code 577K}, {@code 9,500}. */
    public static String compactXp(long xp) {
        if (xp >= 999_500L) {
            String value = String.format(Locale.US, "%.2f", xp / 1_000_000.0);
            while (value.endsWith("0")) {
                value = value.substring(0, value.length() - 1);
            }
            if (value.endsWith(".")) {
                value = value.substring(0, value.length() - 1);
            }
            return value + "M";
        }
        if (xp >= 10_000L) {
            return Math.round(xp / 1000.0) + "K";
        }
        return number(xp);
    }

    /** Human-friendly age for a sync timestamp. */
    public static String relativeTime(long timestampMillis, long nowMillis) {
        long diff = Math.max(0L, nowMillis - timestampMillis);
        if (diff < MINUTE_MS) {
            return "just now";
        }
        if (diff < HOUR_MS) {
            return (diff / MINUTE_MS) + " min ago";
        }
        if (diff < DAY_MS) {
            return (diff / HOUR_MS) + " hr ago";
        }
        if (diff < 7L * DAY_MS) {
            long days = diff / DAY_MS;
            return days == 1L ? "1 day ago" : days + " days ago";
        }
        return new SimpleDateFormat("MMM d, yyyy", Locale.US).format(new Date(timestampMillis));
    }

    /** Formats a 0..1 fraction as a whole percentage, e.g. {@code 42%}. */
    public static String percent(double fraction) {
        double clamped = fraction < 0.0 ? 0.0 : Math.min(1.0, fraction);
        return Math.round(clamped * 100.0) + "%";
    }
}
