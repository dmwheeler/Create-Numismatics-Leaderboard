package com.technophobia.numilb;

import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;
import net.neoforged.neoforge.common.ModConfigSpec;

public final class Config {
    private static final ModConfigSpec.Builder BUILDER = new ModConfigSpec.Builder();

    public static final ModConfigSpec.BooleanValue ENABLED = BUILDER.define("enabled", true);
    public static final ModConfigSpec.EnumValue<Metric> DEFAULT_METRIC = BUILDER.defineEnum("defaultMetric", Metric.TOTAL);
    public static final ModConfigSpec.IntValue DEFAULT_PAGE_SIZE = BUILDER.defineInRange("defaultPageSize", 10, 1, 100);
    public static final ModConfigSpec.IntValue MAX_PAGE_SIZE = BUILDER.defineInRange("maxPageSize", 50, 1, 200);
    public static final ModConfigSpec.IntValue REFRESH_INTERVAL_SECONDS = BUILDER.defineInRange("refreshIntervalSeconds", 120, 10, 86400);
    public static final ModConfigSpec.BooleanValue INCLUDE_ONLINE_ONLY = BUILDER.define("includeOnlineOnly", false);
    public static final ModConfigSpec.BooleanValue INCLUDE_OFFLINE = BUILDER.define("includeOffline", true);
    public static final ModConfigSpec.BooleanValue INCLUDE_MAIN = BUILDER.define("inventory.includeMain", true);
    public static final ModConfigSpec.BooleanValue INCLUDE_OFFHAND = BUILDER.define("inventory.includeOffhand", true);
    public static final ModConfigSpec.BooleanValue INCLUDE_ARMOR = BUILDER.define("inventory.includeArmor", false);
    public static final ModConfigSpec.BooleanValue SHORT_NUMBER_FORMAT = BUILDER.define("numberFormat.short", false);
    public static final ModConfigSpec.BooleanValue USE_GROUPING_SEPARATORS = BUILDER.define("numberFormat.useGroupingSeparators", true);
    public static final ModConfigSpec.IntValue VIEW_PERMISSION_LEVEL = BUILDER.defineInRange("permissions.view", 0, 0, 4);
    public static final ModConfigSpec.IntValue REFRESH_PERMISSION_LEVEL = BUILDER.defineInRange("permissions.refresh", 2, 0, 4);
    public static final ModConfigSpec.IntValue EXPORT_PERMISSION_LEVEL = BUILDER.defineInRange("permissions.export", 2, 0, 4);
    public static final ModConfigSpec.EnumValue<Verbosity> LOG_VERBOSITY = BUILDER.defineEnum("logVerbosity", Verbosity.NORMAL);

    public static final ModConfigSpec.ConfigValue<List<? extends String>> CURRENCY_MAP = BUILDER.defineListAllowEmpty(
            "currencies",
            List.of(
                    "numismatics:spur=1",
                    "numismatics:bevel=8",
                    "numismatics:sprocket=16",
                    "numismatics:cog=64",
                    "numismatics:crown=512",
                    "numismatics:sun=4096"),
            () -> "",
            o -> o instanceof String s && s.contains("="));

    public static final ModConfigSpec SPEC = BUILDER.build();

    private Config() {}

    public static boolean enabled() {
        return ENABLED.get();
    }

    public static Metric defaultMetric() {
        return DEFAULT_METRIC.get();
    }

    public static int boundedPageSize(int requested) {
        int max = MAX_PAGE_SIZE.get();
        int value = requested <= 0 ? DEFAULT_PAGE_SIZE.get() : requested;
        return Math.max(1, Math.min(max, value));
    }

    public static long refreshIntervalTicks() {
        return REFRESH_INTERVAL_SECONDS.get() * 20L;
    }

    public static Map<String, Long> currencyValues() {
        return CURRENCY_MAP.get().stream()
                .map(String::trim)
                .filter(s -> !s.isEmpty() && s.contains("="))
                .map(s -> s.split("=", 2))
                .collect(Collectors.toMap(
                        a -> a[0].trim().toLowerCase(Locale.ROOT),
                        a -> parseLongOrDefault(a[1].trim(), 0L),
                        (a, b) -> b));
    }

    private static long parseLongOrDefault(String value, long fallback) {
        try {
            return Long.parseLong(value);
        } catch (NumberFormatException ignored) {
            return fallback;
        }
    }

    public enum Metric {
        TOTAL,
        BANK,
        INVENTORY;

        public static Metric parse(String input, Metric fallback) {
            try {
                return valueOf(input.toUpperCase(Locale.ROOT));
            } catch (Exception ignored) {
                return fallback;
            }
        }
    }

    public enum Verbosity {
        QUIET,
        NORMAL,
        DEBUG
    }
}
