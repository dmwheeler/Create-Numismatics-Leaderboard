package com.technophobia.numilb.data;

import com.technophobia.numilb.model.LeaderboardEntry;
import com.technophobia.numilb.model.LeaderboardSnapshot;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.util.datafix.DataFixTypes;

public final class LeaderboardSavedData extends SavedData {
    public static final String DATA_ID = "numilb_snapshot";
    public static final SavedData.Factory<LeaderboardSavedData> FACTORY =
            new SavedData.Factory<>(LeaderboardSavedData::create, LeaderboardSavedData::load, DataFixTypes.LEVEL);

    private LeaderboardSnapshot snapshot = LeaderboardSnapshot.empty();

    public static LeaderboardSavedData create() {
        return new LeaderboardSavedData();
    }

    public static LeaderboardSavedData load(CompoundTag tag, HolderLookup.Provider ignored) {
        LeaderboardSavedData data = new LeaderboardSavedData();
        ListTag entriesTag = tag.getList("entries", Tag.TAG_COMPOUND);
        List<LeaderboardEntry> entries = new ArrayList<>(entriesTag.size());
        for (int i = 0; i < entriesTag.size(); i++) {
            CompoundTag e = entriesTag.getCompound(i);
            entries.add(new LeaderboardEntry(
                    UUID.fromString(e.getString("uuid")),
                    e.getString("name"),
                    e.getLong("total"),
                    e.getLong("bank"),
                    e.getLong("inventory"),
                    e.getLong("updated")));
        }
        data.snapshot = new LeaderboardSnapshot(
                entries,
                tag.getLong("lastRefresh"),
                tag.getString("version"),
                tag.getBoolean("bankUnavailable"));
        return data;
    }

    @Override
    public CompoundTag save(CompoundTag tag, HolderLookup.Provider registries) {
        ListTag entriesTag = new ListTag();
        for (LeaderboardEntry entry : snapshot.entries()) {
            CompoundTag e = new CompoundTag();
            e.putString("uuid", entry.playerId().toString());
            e.putString("name", entry.playerName());
            e.putLong("total", entry.totalValue());
            e.putLong("bank", entry.bankValue());
            e.putLong("inventory", entry.inventoryValue());
            e.putLong("updated", entry.lastUpdatedEpochMillis());
            entriesTag.add(e);
        }
        tag.put("entries", entriesTag);
        tag.putLong("lastRefresh", snapshot.lastRefreshEpochMillis());
        tag.putString("version", snapshot.sourceVersion());
        tag.putBoolean("bankUnavailable", snapshot.bankUnavailable());
        return tag;
    }

    public LeaderboardSnapshot snapshot() {
        return snapshot;
    }

    public void setSnapshot(LeaderboardSnapshot snapshot) {
        this.snapshot = snapshot;
        setDirty();
    }
}
