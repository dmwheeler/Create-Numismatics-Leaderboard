package com.technophobia.numilb.service;

import java.util.OptionalLong;
import java.util.UUID;
import net.minecraft.server.MinecraftServer;

public interface BankValueProvider {
    OptionalLong bankValue(MinecraftServer server, UUID playerId);

    default boolean available() {
        return true;
    }
}
