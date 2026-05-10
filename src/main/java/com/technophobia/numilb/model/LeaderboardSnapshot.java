package com.technophobia.numilb.model;

import com.technophobia.numilb.Config;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.UUID;

public final class LeaderboardSnapshot {
    private final List<LeaderboardEntry> entries;
    private final long lastRefreshEpochMillis;
    private final String sourceVersion;
    private final boolean bankUnavailable;

    public LeaderboardSnapshot(List<LeaderboardEntry> entries, long lastRefreshEpochMillis, String sourceVersion, boolean bankUnavailable) {
        this.entries = List.copyOf(entries);
        this.lastRefreshEpochMillis = lastRefreshEpochMillis;
        this.sourceVersion = sourceVersion;
        this.bankUnavailable = bankUnavailable;
    }

    public List<LeaderboardEntry> entries() {
        return entries;
    }

    public long lastRefreshEpochMillis() {
        return lastRefreshEpochMillis;
    }

    public String sourceVersion() {
        return sourceVersion;
    }

    public boolean bankUnavailable() {
        return bankUnavailable;
    }

    public List<LeaderboardEntry> page(Config.Metric metric, int page, int pageSize) {
        List<LeaderboardEntry> sorted = new ArrayList<>(entries);
        sorted.sort(comparator(metric));
        int safePage = Math.max(1, page);
        int from = (safePage - 1) * pageSize;
        if (from >= sorted.size()) {
            return List.of();
        }
        int to = Math.min(sorted.size(), from + pageSize);
        return sorted.subList(from, to);
    }

    public LeaderboardEntry findByPlayer(String playerOrUuid) {
        String needle = playerOrUuid.toLowerCase(Locale.ROOT);
        for (LeaderboardEntry entry : entries) {
            if (entry.playerName().equalsIgnoreCase(playerOrUuid) || entry.playerId().toString().equalsIgnoreCase(needle)) {
                return entry;
            }
        }
        return null;
    }

    public static Comparator<LeaderboardEntry> comparator(Config.Metric metric) {
        return Comparator
                .comparingLong((LeaderboardEntry e) -> selectedValue(e, metric)).reversed()
                .thenComparing(Comparator.comparingLong(LeaderboardEntry::totalValue).reversed())
                .thenComparing(e -> e.playerId().toString());
    }

    private static long selectedValue(LeaderboardEntry entry, Config.Metric metric) {
        return switch (metric) {
            case BANK -> entry.bankValue();
            case INVENTORY -> entry.inventoryValue();
            case TOTAL -> entry.totalValue();
        };
    }

    public static LeaderboardSnapshot empty() {
        return new LeaderboardSnapshot(List.of(), 0L, "empty", true);
    }
}
