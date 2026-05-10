package com.technophobia.numilb.model;

import java.util.UUID;

public record LeaderboardEntry(
        UUID playerId,
        String playerName,
        long totalValue,
        long bankValue,
        long inventoryValue,
        long lastUpdatedEpochMillis) {}
