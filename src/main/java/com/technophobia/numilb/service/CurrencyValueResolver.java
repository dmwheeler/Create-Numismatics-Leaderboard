package com.technophobia.numilb.service;

import com.technophobia.numilb.Config;
import java.util.Map;

public final class CurrencyValueResolver {
    private CurrencyValueResolver() {}

    public static long valueOf(String itemId, int count) {
        return valueOf(itemId, count, Config.currencyValues());
    }

    public static long valueOf(String itemId, int count, Map<String, Long> values) {
        if (count <= 0) {
            return 0L;
        }
        String normalized = itemId.toLowerCase();
        long unit = values.getOrDefault(normalized, 0L);
        if (unit == 0L) {
            unit = values.getOrDefault(remapNamespace(normalized), 0L);
        }
        return unit * count;
    }

    private static String remapNamespace(String id) {
        if (id.startsWith("create_numismatics:")) {
            return "numismatics:" + id.substring("create_numismatics:".length());
        }
        if (id.startsWith("numismatics:")) {
            return "create_numismatics:" + id.substring("numismatics:".length());
        }
        return id;
    }
}
