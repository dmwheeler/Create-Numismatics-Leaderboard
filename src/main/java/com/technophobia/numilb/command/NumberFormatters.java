package com.technophobia.numilb.command;

import com.technophobia.numilb.Config;
import java.text.NumberFormat;
import java.util.Locale;

public final class NumberFormatters {
    private NumberFormatters() {}

    public static String format(long value) {
        if (Config.SHORT_NUMBER_FORMAT.get()) {
            return shortFormat(value);
        }
        NumberFormat nf = NumberFormat.getIntegerInstance(Locale.US);
        nf.setGroupingUsed(Config.USE_GROUPING_SEPARATORS.get());
        return nf.format(value);
    }

    private static String shortFormat(long value) {
        if (value >= 1_000_000_000L) return String.format(Locale.US, "%.1fb", value / 1_000_000_000.0);
        if (value >= 1_000_000L) return String.format(Locale.US, "%.1fm", value / 1_000_000.0);
        if (value >= 1_000L) return String.format(Locale.US, "%.1fk", value / 1_000.0);
        return String.valueOf(value);
    }
}
