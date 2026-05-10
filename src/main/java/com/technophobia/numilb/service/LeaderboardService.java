package com.technophobia.numilb.service;

import com.technophobia.numilb.Config;
import com.technophobia.numilb.CreateNumismaticsLeaderboard;
import com.technophobia.numilb.data.LeaderboardSavedData;
import com.technophobia.numilb.model.LeaderboardEntry;
import com.technophobia.numilb.model.LeaderboardSnapshot;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.Map;
import java.util.List;
import java.util.UUID;
import java.util.WeakHashMap;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.atomic.AtomicBoolean;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.storage.LevelResource;

public final class LeaderboardService {
    private static final String SNAPSHOT_VERSION = "1";
    private static final Map<MinecraftServer, LeaderboardService> INSTANCES = new WeakHashMap<>();
    private final MinecraftServer server;
    private final ExecutorService executor = Executors.newSingleThreadExecutor(r -> new Thread(r, "numilb-refresh"));
    private final AtomicBoolean refreshRunning = new AtomicBoolean(false);
    private final InventoryValueScanner inventoryScanner = new InventoryValueScanner();
    private final BankValueProvider bankValueProvider = new NumismaticsBankValueProvider();
    private long nextRefreshTick = 0L;

    private LeaderboardService(MinecraftServer server) {
        this.server = server;
    }

    public static LeaderboardService get(MinecraftServer server) {
        synchronized (INSTANCES) {
            return INSTANCES.computeIfAbsent(server, LeaderboardService::new);
        }
    }

    public void initialize() {
        LeaderboardSavedData savedData = savedData();
        if (!SNAPSHOT_VERSION.equals(savedData.snapshot().sourceVersion())) {
            CreateNumismaticsLeaderboard.LOGGER.info("Leaderboard snapshot version mismatch, forcing refresh.");
            refreshAsync(false);
        } else {
            CreateNumismaticsLeaderboard.LOGGER.info("Loaded leaderboard snapshot with {} entries.", savedData.snapshot().entries().size());
        }
        scheduleNextPeriodicRefresh();
        refreshAsync(false);
    }

    public void onServerTick() {
        if (server.getTickCount() >= nextRefreshTick) {
            refreshAsync(false);
            scheduleNextPeriodicRefresh();
        }
    }

    public LeaderboardSnapshot currentSnapshot() {
        return savedData().snapshot();
    }

    public void refreshAsync(boolean announce) {
        if (!refreshRunning.compareAndSet(false, true)) {
            return;
        }
        long start = System.currentTimeMillis();
        if (announce) {
            CreateNumismaticsLeaderboard.LOGGER.info("Starting leaderboard refresh...");
        }
        executor.submit(() -> {
            try {
                refreshInternal();
            } finally {
                long ms = System.currentTimeMillis() - start;
                CreateNumismaticsLeaderboard.LOGGER.info("Leaderboard refresh complete in {} ms.", ms);
                refreshRunning.set(false);
            }
        });
    }

    public void refreshPlayerAsync(UUID uuid) {
        refreshAsync(false);
    }

    private void refreshInternal() {
        Path playerDataDir = server.getWorldPath(LevelResource.PLAYER_DATA_DIR);
        List<UUID> uuids = collectPlayerUuids(playerDataDir, server.getPlayerList().getPlayers());
        List<LeaderboardEntry> entries = new ArrayList<>(uuids.size());
        int failures = 0;
        boolean bankUnavailable = false;
        for (UUID uuid : uuids) {
            try {
                ScanResult result = scanSingle(uuid, playerDataDir);
                if (result != null) {
                    entries.add(result.entry());
                    bankUnavailable = bankUnavailable || result.bankUnavailable();
                }
            } catch (Exception e) {
                failures++;
                CreateNumismaticsLeaderboard.LOGGER.warn("Failed to parse player {}", uuid, e);
            }
        }
        entries.sort(Comparator.comparing(e -> e.playerId().toString()));
        LeaderboardSnapshot snapshot = new LeaderboardSnapshot(entries, System.currentTimeMillis(), SNAPSHOT_VERSION, bankUnavailable);
        final int finalFailures = failures;
        final int processed = entries.size();
        server.execute(() -> {
            savedData().setSnapshot(snapshot);
            CreateNumismaticsLeaderboard.LOGGER.info("Players processed: {}, failures: {}", processed, finalFailures);
        });
    }

    private ScanResult scanSingle(UUID uuid, Path playerDataDir) throws IOException {
        ServerPlayer online = server.getPlayerList().getPlayer(uuid);
        long inventory = online != null ? inventoryScanner.onlineValue(online) : inventoryScanner.offlineValue(playerDataDir, uuid);
        var maybeBank = bankValueProvider.bankValue(server, uuid);
        long bank = maybeBank.orElse(0L);
        long total = inventory + bank;
        String name = resolveName(uuid, online);
        return new ScanResult(new LeaderboardEntry(uuid, name, total, bank, inventory, Instant.now().toEpochMilli()), maybeBank.isEmpty());
    }

    private String resolveName(UUID uuid, ServerPlayer online) {
        if (online != null) {
            return online.getGameProfile().getName();
        }
        var profile = server.getProfileCache().get(uuid);
        return profile.map(gameProfile -> gameProfile.getName()).orElse(uuid.toString());
    }

    private List<UUID> collectPlayerUuids(Path playerDataDir, Collection<ServerPlayer> onlinePlayers) {
        List<UUID> list = new ArrayList<>();
        for (ServerPlayer player : onlinePlayers) {
            list.add(player.getUUID());
        }
        if (Config.INCLUDE_ONLINE_ONLY.get()) {
            return list;
        }
        if (!Config.INCLUDE_OFFLINE.get()) {
            return list;
        }
        if (!Files.isDirectory(playerDataDir)) {
            return list;
        }
        try (var stream = Files.list(playerDataDir)) {
            stream.filter(p -> p.getFileName().toString().endsWith(".dat")).forEach(p -> {
                String name = p.getFileName().toString().replace(".dat", "");
                try {
                    UUID uuid = UUID.fromString(name);
                    if (!list.contains(uuid)) {
                        list.add(uuid);
                    }
                } catch (IllegalArgumentException ignored) {
                }
            });
        } catch (IOException e) {
            CreateNumismaticsLeaderboard.LOGGER.warn("Could not scan playerdata dir {}", playerDataDir, e);
        }
        return list;
    }

    private LeaderboardSavedData savedData() {
        ServerLevel overworld = server.overworld();
        return overworld.getDataStorage().computeIfAbsent(LeaderboardSavedData.FACTORY, LeaderboardSavedData.DATA_ID);
    }

    private void scheduleNextPeriodicRefresh() {
        nextRefreshTick = server.getTickCount() + Config.refreshIntervalTicks();
    }

    private record ScanResult(LeaderboardEntry entry, boolean bankUnavailable) {}
}
