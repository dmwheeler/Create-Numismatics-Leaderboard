package com.technophobia.numilb.service;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;
import java.util.Map;

class CurrencyValueResolverTest {
    @Test
    void defaultCurrencyConversionWorks() {
        Map<String, Long> values = Map.of(
                "numismatics:spur", 1L,
                "numismatics:bevel", 8L,
                "numismatics:sprocket", 16L,
                "numismatics:cog", 64L,
                "numismatics:crown", 512L,
                "numismatics:sun", 4096L);
        Assertions.assertEquals(1L, CurrencyValueResolver.valueOf("numismatics:spur", 1, values));
        Assertions.assertEquals(16L, CurrencyValueResolver.valueOf("numismatics:sprocket", 1, values));
        Assertions.assertEquals(8192L, CurrencyValueResolver.valueOf("numismatics:sun", 2, values));
        Assertions.assertEquals(8192L, CurrencyValueResolver.valueOf("create_numismatics:sun", 2, values));
    }

    @Test
    void unknownItemHasZeroValue() {
        Assertions.assertEquals(0L, CurrencyValueResolver.valueOf("minecraft:stone", 64, Map.of()));
    }
}
